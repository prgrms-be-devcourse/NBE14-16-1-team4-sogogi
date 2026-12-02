import { useState } from 'react'
import { getOrders, updateOrder, cancelOrder } from '../../api/orderApi.js'
import OrderEditModal from '../../components/OrderEditModal.jsx'
import ConfirmDialog from '../../components/admin/ConfirmDialog.jsx'
import './OrdersPage.css'
import { productImage } from '../../utils/productImage.js'

// 서버 상태값 → 화면에 보여 줄 한글 (팀 결정: 취소는 "취소됨")
const STATUS_LABEL = {
    ORDERED: '배송 준비중',
    SHIPPED: '배송 완료',
    CANCELED: '취소됨',
}

export default function OrdersPage() {
    const [email, setEmail] = useState('')        // 입력한 이메일
    const [searchedEmail, setSearchedEmail] = useState('') // 마지막으로 조회에 성공한 이메일
    const [orders, setOrders] = useState(null)    // 조회한 주문 목록 (null = 아직 조회 안 함)
    const [loading, setLoading] = useState(false) // 불러오는 중인지
    const [error, setError] = useState('')        // 에러 메시지
    // { type: 'edit', order } | { type: 'cancel', order } | null
    const [dialog, setDialog] = useState(null)

    // 조회 버튼을 누르면 이메일로 내 주문을 불러온다.
    // 이전 이메일의 주문이 남아 보이지 않도록 시작할 때 목록을 비운다.
    const handleSearch = (e) => {
        e.preventDefault()
        setLoading(true)
        setError('')
        setOrders(null)
        getOrders(email)
            .then((data) => {
                setOrders(data)
                setSearchedEmail(email)
            })
            .catch((err) => setError(err.message))
            .finally(() => setLoading(false))
    }

    // 수정·취소가 실패하면(예: 그사이 배송됨 → 409) 서버의 실제 상태로 목록을 다시 불러온다.
    const refreshOrders = () => getOrders(searchedEmail).then(setOrders).catch(() => {})

    const closeDialog = () => setDialog(null)

    // 서버가 돌려준 주문으로 목록의 같은 주문을 바꿔 끼운다.
    const replaceOrder = (updated) => {
        setOrders((prev) => prev.map((o) => (o.orderId === updated.orderId ? updated : o)))
        closeDialog()
    }

    // 실패하면 목록을 새로 고치고, 모달이 에러 메시지를 보여 주도록 예외를 그대로 던진다.
    const handleUpdate = async (input) => {
        try {
            replaceOrder(await updateOrder(dialog.order.orderId, input))
        } catch (err) {
            refreshOrders()
            throw err
        }
    }

    const handleCancel = async () => {
        try {
            replaceOrder(await cancelOrder(dialog.order.orderId))
        } catch (err) {
            refreshOrders()
            throw err
        }
    }

    return (
        <section className="my-orders">
            <header className="my-orders__intro">
                <h2>내 주문 조회</h2>
                <p>주문할 때 입력한 이메일로 주문 내역을 확인하고, 배송 전이면 수정·취소할 수 있어요.</p>
            </header>

            <form className="my-orders__search" onSubmit={handleSearch}>
                <input
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="주문할 때 입력한 이메일"
                />
                <button type="submit" className="primary" disabled={loading}>조회</button>
            </form>

            {loading && <p className="empty">주문을 불러오는 중...</p>}
            {error && <p className="error-message" role="alert">{error}</p>}

            {orders && orders.length === 0 && (
                <p className="empty">주문 내역이 없습니다.</p>
            )}

            {orders && orders.map((order) => {
                // 배송 전(ORDERED)만 수정·취소할 수 있다. (서버도 409로 막는다)
                const editable = order.status === 'ORDERED'
                return (
                    <article key={order.orderId} className={`order-card ${order.status.toLowerCase()}`}>
                        <header className="order-card__header">
                            <div>
                                <span className="order-card__no">Order No. {order.orderId}</span>
                                <span className="order-card__date">배송일 {order.deliveryDate}</span>
                            </div>
                            <span className="status">{STATUS_LABEL[order.status]}</span>
                        </header>

                        {/* 상품 한 줄: 그림 · 이름 · 단가 × 수량 · 금액 (item.price는 주문 당시 단가) */}
                        <ul className="order-card__items">
                            {order.items.map((item) => (
                                <li key={item.productId}>
                                    <img src={productImage(item.productId)} alt="" />
                                    <span className="item-name">{item.name}</span>
                                    <span className="item-qty">{item.price.toLocaleString()}원 × {item.quantity}</span>
                                    <span className="item-sum">{(item.price * item.quantity).toLocaleString()}원</span>
                                </li>
                            ))}
                        </ul>

                        <div className="order-card__summary">
                            <p className="address">
                                <span>배송지</span>
                                {order.address} ({order.postcode})
                            </p>
                            <p className="total">
                                <span>총금액</span>
                                <strong>{order.totalPrice.toLocaleString()}원</strong>
                            </p>
                        </div>

                        <div className="order-card__actions">
                            <button type="button" disabled={!editable} onClick={() => setDialog({ type: 'edit', order })}>
                                수정
                            </button>
                            <button type="button" className="danger" disabled={!editable} onClick={() => setDialog({ type: 'cancel', order })}>
                                주문 취소
                            </button>
                        </div>
                    </article>
                )
            })}

            {dialog?.type === 'edit' && (
                <OrderEditModal order={dialog.order} onSubmit={handleUpdate} onClose={closeDialog} />
            )}

            {dialog?.type === 'cancel' && (
                <ConfirmDialog
                    title="주문 취소"
                    message={`주문번호 ${dialog.order.orderId}을(를) 취소할까요? 취소한 주문은 되돌릴 수 없습니다.`}
                    confirmLabel="주문 취소"
                    onConfirm={handleCancel}
                    onClose={closeDialog}
                />
            )}
        </section>
    )
}
