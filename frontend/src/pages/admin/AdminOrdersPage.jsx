import { useEffect, useState } from 'react'
import { getAdminOrders, changeOrderStatus } from '../../api/orderApi.js'
import ConfirmDialog from '../../components/admin/ConfirmDialog.jsx'
import './AdminProductsPage.css'
import './AdminOrdersPage.css'

// 서버 상태값 → 화면에 보여 줄 한글 (고객 주문 화면과 같은 표기)
const STATUS_LABEL = {
    ORDERED: '배송 준비중',
    SHIPPED: '배송 완료',
    CANCELED: '취소됨',
}

// 브라우저 기준 오늘 날짜(yyyy-MM-dd). toISOString()은 UTC라 자정 전후로 하루가 어긋난다.
function today() {
    const d = new Date()
    const mm = String(d.getMonth() + 1).padStart(2, '0')
    const dd = String(d.getDate()).padStart(2, '0')
    return `${d.getFullYear()}-${mm}-${dd}`
}

function summarizeItems(items) {
    return items.map((item) => `${item.name} x ${item.quantity}`).join(', ')
}

export default function AdminOrdersPage() {
    const [deliveryDate, setDeliveryDate] = useState(today)
    // 마지막으로 받은 응답. date가 지금 고른 배송일과 다르면 아직 불러오는 중이다.
    const [result, setResult] = useState({ date: null, orders: [], error: '' })
    // 배송 완료로 바꾸려는 주문 (확인 창용)
    const [shipping, setShipping] = useState(null)

    const loadOrders = (date) =>
        getAdminOrders(date)
            .then((orders) => setResult({ date, orders, error: '' }))
            .catch((err) => setResult({ date, orders: [], error: err.message }))

    useEffect(() => {
        if (!deliveryDate) return
        let ignore = false // 날짜를 빠르게 바꿀 때 늦게 온 이전 응답을 버린다.
        getAdminOrders(deliveryDate)
            .then((orders) => !ignore && setResult({ date: deliveryDate, orders, error: '' }))
            .catch((err) => !ignore && setResult({ date: deliveryDate, orders: [], error: err.message }))
        return () => {
            ignore = true
        }
    }, [deliveryDate])

    const loading = Boolean(deliveryDate) && result.date !== deliveryDate
    const orders = loading ? [] : result.orders

    // 합계는 취소된 주문을 빼고 계산한다.
    const activeOrders = orders.filter((o) => o.status !== 'CANCELED')
    const canceledCount = orders.length - activeOrders.length
    const totalAmount = activeOrders.reduce((sum, o) => sum + o.totalPrice, 0)
    const shippedCount = orders.filter((o) => o.status === 'SHIPPED').length
    const readyCount = activeOrders.length - shippedCount

    // 표 위 요약 카드 (취소 제외 기준)
    const stats = [
        { label: '주문', value: `${activeOrders.length}건` },
        { label: STATUS_LABEL.ORDERED, value: `${readyCount}건` },
        { label: STATUS_LABEL.SHIPPED, value: `${shippedCount}건` },
        { label: '매출', value: `${totalAmount.toLocaleString()}원` },
    ]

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
                orders: prev.orders.map((o) => (o.orderId === updated.orderId ? updated : o)),
            }))
            setShipping(null)
        } catch (err) {
            loadOrders(result.date)
            throw err
        }
    }

    return (
        <section className="admin-products admin-orders">
            <div className="admin-products__header">
                <div>
                    <p className="admin-eyebrow">Orders</p>
                    <h1>주문 관리</h1>
                    <p className="admin-subtitle">배송일별 주문을 확인하고 배송 완료로 바꿔요</p>
                </div>
                <label className="admin-orders__date">
                    배송일
                    <input
                        type="date"
                        value={deliveryDate}
                        onChange={(e) => setDeliveryDate(e.target.value)}
                    />
                </label>
            </div>

            {result.error && !loading && <p className="error-message" role="alert">{result.error}</p>}

            {deliveryDate && !loading && (
                <ul className="admin-stats">
                    {stats.map((stat) => (
                        <li key={stat.label}>
                            <span>{stat.label}</span>
                            <strong>{stat.value}</strong>
                        </li>
                    ))}
                </ul>
            )}

            <table className="admin-table">
                <thead>
                    <tr>
                        <th className="id">주문번호</th>
                        <th>이메일</th>
                        <th>상품</th>
                        <th>배송지</th>
                        <th className="num">총금액</th>
                        <th>상태</th>
                    </tr>
                </thead>
                <tbody>
                    {!deliveryDate ? (
                        <tr><td colSpan={6} className="empty">배송일을 선택하세요.</td></tr>
                    ) : loading ? (
                        <tr><td colSpan={6} className="empty">불러오는 중...</td></tr>
                    ) : orders.length === 0 ? (
                        <tr><td colSpan={6} className="empty">이 배송일의 주문이 없습니다.</td></tr>
                    ) : (
                        orders.map((order) => (
                            <tr key={order.orderId} className={order.status.toLowerCase()}>
                                <td className="id">#{order.orderId}</td>
                                <td className="email">{order.email}</td>
                                <td className="name">{summarizeItems(order.items)}</td>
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
                            <td colSpan={4}>
                                총 {activeOrders.length}건
                                {canceledCount > 0 && <span className="muted"> (취소 {canceledCount}건 제외)</span>}
                            </td>
                            <td className="num">{totalAmount.toLocaleString()}원</td>
                            <td />
                        </tr>
                    </tfoot>
                )}
            </table>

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
