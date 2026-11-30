import { useEffect, useState } from 'react'
import { getAdminOrders, changeOrderStatus } from '../../api/orderApi.js'
import ConfirmDialog from '../../components/admin/ConfirmDialog.jsx'
import Pagination from '../../components/admin/Pagination.jsx'
import { productImage } from '../../utils/productImage.js'
import './AdminProductsPage.css'
import './AdminOrdersPage.css'

// 서버 상태값 → 화면에 보여 줄 한글 (고객 주문 화면과 같은 표기)
const STATUS_LABEL = {
    ORDERED: '배송 준비중',
    SHIPPED: '배송 완료',
    CANCELED: '취소됨',
}

const SORT_OPTIONS = [
    { value: 'id,desc', label: '최신 주문순' },
    { value: 'id,asc', label: '오래된 주문순' },
    { value: 'deliveryDate,asc', label: '배송일 빠른순' },
    { value: 'deliveryDate,desc', label: '배송일 늦은순' },
]

const SIZE_OPTIONS = [10, 20, 50]

// 처음 화면은 조건 없이 전체 주문을 최신순으로 보여 준다.
// (배송일을 브라우저의 오늘로 채우면 14시 마감 이후 주문은 다음 날 배송 그룹이라 보이지 않는다.)
const EMPTY_FILTERS = { deliveryDate: '', productName: '', startDate: '', endDate: '', status: '' }

function summarizeItems(items) {
    return items.map((item) => `${item.name} × ${item.quantity}`).join(', ')
}

// 상태별 건수 카드 순서 ('' = 전체)
const COUNT_STATUSES = ['', 'ORDERED', 'SHIPPED', 'CANCELED']
const COUNT_LABEL = { '': '전체 주문', ...STATUS_LABEL }

export default function AdminOrdersPage() {
    // 입력 중인 검색 조건 (검색 버튼을 눌러야 적용된다)
    const [filters, setFilters] = useState(EMPTY_FILTERS)
    // 실제로 서버에 요청할 조건 + 페이지
    const [query, setQuery] = useState({ ...EMPTY_FILTERS, page: 0, size: 10, sort: 'id,desc' })
    // 마지막으로 받은 응답. key가 지금 query와 다르면 아직 불러오는 중이다.
    const [result, setResult] = useState({ key: null, data: null, error: '' })
    // 배송 완료로 바꾸려는 주문 (확인 창용)
    const [shipping, setShipping] = useState(null)

    const queryKey = JSON.stringify(query)

    const loadOrders = (q) =>
        getAdminOrders(q)
            .then((data) => setResult({ key: JSON.stringify(q), data, error: '' }))
            .catch((err) => setResult({ key: JSON.stringify(q), data: null, error: err.message }))

    useEffect(() => {
        let ignore = false // 조건·페이지를 빠르게 바꿀 때 늦게 온 이전 응답을 버린다.
        const q = JSON.parse(queryKey)
        getAdminOrders(q)
            .then((data) => !ignore && setResult({ key: queryKey, data, error: '' }))
            .catch((err) => !ignore && setResult({ key: queryKey, data: null, error: err.message }))
        return () => {
            ignore = true
        }
    }, [queryKey])

    // 상태별 건수 카드: 상태 조건만 빼고 같은 검색 조건으로 상태마다 개수(totalElements)만 받는다.
    // 페이지와 상관없는 전체 개수라 페이지를 넘겨도 바뀌지 않는다. (size=1로 요청해 목록은 거의 받지 않음)
    const countKey = JSON.stringify({
        deliveryDate: query.deliveryDate,
        productName: query.productName,
        startDate: query.startDate,
        endDate: query.endDate,
    })
    const [counts, setCounts] = useState({ key: null, values: null })

    useEffect(() => {
        let ignore = false
        const base = { ...JSON.parse(countKey), page: 0, size: 1 }
        Promise.all(COUNT_STATUSES.map((status) => getAdminOrders({ ...base, status })))
            .then((pages) => {
                if (ignore) return
                const values = Object.fromEntries(COUNT_STATUSES.map((status, i) => [status, pages[i].totalElements]))
                setCounts({ key: countKey, values })
            })
            .catch(() => !ignore && setCounts({ key: countKey, values: null }))
        return () => {
            ignore = true
        }
    }, [countKey])

    // 카드를 누르면 그 상태로 바로 거른다. (전체 카드 = 상태 조건 없음)
    const handleStatusCard = (status) => {
        setFilters((prev) => ({ ...prev, status }))
        setQuery((prev) => ({ ...prev, status, page: 0 }))
    }

    const loading = result.key !== queryKey
    const page = loading ? null : result.data
    const orders = page?.content ?? []

    // 합계는 현재 페이지에서 취소된 주문을 빼고 계산한다.
    const activeOrders = orders.filter((o) => o.status !== 'CANCELED')
    const canceledCount = orders.length - activeOrders.length
    const pageAmount = activeOrders.reduce((sum, o) => sum + o.totalPrice, 0)

    const updateFilter = (name) => (e) => setFilters((prev) => ({ ...prev, [name]: e.target.value }))

    const handleSearch = (e) => {
        e.preventDefault()
        setQuery((prev) => ({ ...prev, ...filters, productName: filters.productName.trim(), page: 0 }))
    }

    const handleReset = () => {
        setFilters(EMPTY_FILTERS)
        setQuery((prev) => ({ ...prev, ...EMPTY_FILTERS, page: 0 }))
    }

    const handlePageChange = (nextPage) => setQuery((prev) => ({ ...prev, page: nextPage }))

    const handleSortChange = (e) => setQuery((prev) => ({ ...prev, sort: e.target.value, page: 0 }))

    const handleSizeChange = (e) => setQuery((prev) => ({ ...prev, size: Number(e.target.value), page: 0 }))

    const handleStatusChange = (order, status) => {
        // 서버가 허용하는 전이는 ORDERED → SHIPPED 하나뿐이다.
        if (status === 'SHIPPED') setShipping(order)
    }

    // 실패하면(예: 그사이 고객이 취소 → 409) 서버의 실제 상태로 목록을 다시 불러오고,
    // 확인 창이 에러 메시지를 보여 주도록 예외를 그대로 던진다.
    const handleShip = async () => {
        try {
            const updated = await changeOrderStatus(shipping.orderId, 'SHIPPED')
            setResult((prev) => ({
                ...prev,
                data: {
                    ...prev.data,
                    content: prev.data.content.map((o) => (o.orderId === updated.orderId ? updated : o)),
                },
            }))
            // 상태별 카드 숫자도 한 건 옮긴다. (배송 준비중 → 배송 완료)
            setCounts((prev) => (prev.values
                ? { ...prev, values: { ...prev.values, ORDERED: prev.values.ORDERED - 1, SHIPPED: prev.values.SHIPPED + 1 } }
                : prev))
            setShipping(null)
        } catch (err) {
            loadOrders(query)
            throw err
        }
    }

    return (
        <section className="admin-products admin-orders">
            <div className="admin-products__header">
                <div>
                    <p className="admin-eyebrow">Orders</p>
                    <h1>주문 관리</h1>
                    <p className="admin-subtitle">주문을 검색하고 배송 완료로 바꿔요</p>
                </div>
            </div>

            <ul className="admin-stats admin-stats--filter" aria-label="상태별 주문 수">
                {COUNT_STATUSES.map((status) => (
                    <li key={status || 'ALL'}>
                        <button
                            type="button"
                            className={query.status === status ? 'is-active' : ''}
                            aria-pressed={query.status === status}
                            onClick={() => handleStatusCard(status)}
                        >
                            <span>{COUNT_LABEL[status]}</span>
                            <strong>{counts.values ? `${counts.values[status].toLocaleString()}건` : '–'}</strong>
                        </button>
                    </li>
                ))}
            </ul>

            <form className="admin-orders__search" onSubmit={handleSearch} aria-label="주문 검색">
                <label>
                    배송일
                    <input type="date" value={filters.deliveryDate} onChange={updateFilter('deliveryDate')} />
                </label>
                <label>
                    상품명
                    <input
                        type="search"
                        placeholder="상품명 일부"
                        value={filters.productName}
                        onChange={updateFilter('productName')}
                    />
                </label>
                <label>
                    주문일
                    <span className="admin-orders__range">
                        <input
                            type="date"
                            aria-label="주문일 시작"
                            value={filters.startDate}
                            max={filters.endDate || undefined}
                            onChange={updateFilter('startDate')}
                        />
                        ~
                        <input
                            type="date"
                            aria-label="주문일 끝"
                            value={filters.endDate}
                            min={filters.startDate || undefined}
                            onChange={updateFilter('endDate')}
                        />
                    </span>
                </label>
                <label>
                    상태
                    <select value={filters.status} onChange={updateFilter('status')}>
                        <option value="">전체</option>
                        {Object.entries(STATUS_LABEL).map(([value, label]) => (
                            <option key={value} value={value}>{label}</option>
                        ))}
                    </select>
                </label>
                <div className="admin-orders__search-actions">
                    <button type="submit" className="primary">검색</button>
                    <button type="button" onClick={handleReset}>전체 보기</button>
                </div>
            </form>

            <div className="admin-orders__toolbar">
                <span className="admin-orders__count">
                    {page && <>검색 결과 <strong>{page.totalElements.toLocaleString()}</strong>건</>}
                </span>
                <span className="admin-orders__toolbar-controls">
                    <select aria-label="정렬" value={query.sort} onChange={handleSortChange}>
                        {SORT_OPTIONS.map((o) => (
                            <option key={o.value} value={o.value}>{o.label}</option>
                        ))}
                    </select>
                    <select aria-label="페이지당 개수" value={query.size} onChange={handleSizeChange}>
                        {SIZE_OPTIONS.map((n) => (
                            <option key={n} value={n}>{n}개씩</option>
                        ))}
                    </select>
                </span>
            </div>

            {result.error && !loading && <p className="error-message" role="alert">{result.error}</p>}

            <table className="admin-table">
                <thead>
                    <tr>
                        <th className="id nowrap">주문번호</th>
                        <th className="nowrap">배송일</th>
                        <th>이메일</th>
                        <th>상품</th>
                        <th>배송지</th>
                        <th className="num">총금액</th>
                        <th>상태</th>
                    </tr>
                </thead>
                <tbody>
                    {loading ? (
                        <tr><td colSpan={7} className="empty">불러오는 중...</td></tr>
                    ) : orders.length === 0 ? (
                        <tr><td colSpan={7} className="empty">조건에 맞는 주문이 없습니다.</td></tr>
                    ) : (
                        orders.map((order) => (
                            <tr key={order.orderId} className={order.status.toLowerCase()}>
                                <td className="id nowrap">#{order.orderId}</td>
                                <td className="date nowrap">{order.deliveryDate}</td>
                                <td className="email">{order.email}</td>
                                <td className="name">
                                    <div className="product-cell">
                                        <img src={productImage(order.items[0]?.productId)} alt="" />
                                        <span>{summarizeItems(order.items)}</span>
                                    </div>
                                </td>
                                <td className="address">{order.address} <span>({order.postcode})</span></td>
                                <td className="num price">{order.totalPrice.toLocaleString()}원</td>
                                <td>
                                    {/* 배송 준비중일 때만 바꿀 수 있다. 취소는 고객만 한다. */}
                                    <select
                                        className="status-select"
                                        aria-label={`주문번호 ${order.orderId} 상태`}
                                        value={order.status}
                                        disabled={order.status !== 'ORDERED'}
                                        onChange={(e) => handleStatusChange(order, e.target.value)}
                                    >
                                        <option value="ORDERED">{STATUS_LABEL.ORDERED}</option>
                                        <option value="SHIPPED">{STATUS_LABEL.SHIPPED}</option>
                                        {order.status === 'CANCELED' && (
                                            <option value="CANCELED">{STATUS_LABEL.CANCELED}</option>
                                        )}
                                    </select>
                                </td>
                            </tr>
                        ))
                    )}
                </tbody>
                {!loading && orders.length > 0 && (
                    <tfoot>
                        <tr>
                            <td colSpan={5}>
                                이 페이지 {activeOrders.length}건
                                {canceledCount > 0 && <span className="muted"> (취소 {canceledCount}건 제외)</span>}
                            </td>
                            <td className="num">{pageAmount.toLocaleString()}원</td>
                            <td />
                        </tr>
                    </tfoot>
                )}
            </table>

            {page && <Pagination page={page.page} totalPages={page.totalPages} onChange={handlePageChange} />}

            {shipping && (
                <ConfirmDialog
                    title="배송 완료 처리"
                    message={`주문번호 ${shipping.orderId}을(를) 배송 완료로 바꿀까요? 배송 완료 후에는 되돌릴 수 없고, 고객도 주문을 수정·취소할 수 없습니다.`}
                    confirmLabel="배송 완료"
                    onConfirm={handleShip}
                    onClose={() => setShipping(null)}
                />
            )}
        </section>
    )
}
