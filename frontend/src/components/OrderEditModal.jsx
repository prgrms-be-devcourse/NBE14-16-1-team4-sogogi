import { useState } from 'react'
import './Modal.css'
import { MAX_QUANTITY } from '../constants/order.js'
// 수량 입력값(문자열)이 1 ~ MAX_QUANTITY 사이의 정수인지
const isValidQuantity = (value) => value !== '' && Number.isInteger(Number(value)) && Number(value) >= 1 && Number(value) <= MAX_QUANTITY
// 안내 문구를 보여 줄지: 1이거나, 1보다 작은 값을 입력했을 때
const isMinOrBelow = (value) => value !== '' && Number(value) <= 1
// 안내 문구를 보여 줄지: 최대치이거나, 최대치보다 큰 값을 입력했을 때
const isMaxOrAbove = (value) => value !== '' && Number(value) >= MAX_QUANTITY
// 배송 전 주문의 배송지와 상품 수량을 바꾸는 모달. (PUT /api/orders/{id})
export default function OrderEditModal({ order, onSubmit, onClose }) {
    const [address, setAddress] = useState(order.address)
    const [postcode, setPostcode] = useState(order.postcode)
    // { 상품 id: 수량 } — 입력 중에는 문자열로 들고 있다가 보낼 때 숫자로 바꾼다.
    const [quantities, setQuantities] = useState(() =>
        Object.fromEntries(order.items.map((item) => [item.productId, String(item.quantity)])),
    )
    const [error, setError] = useState('')
    const [submitting, setSubmitting] = useState(false)

    const changeQuantity = (productId, value) => {
        setQuantities((prev) => ({ ...prev, [productId]: value }))
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError('')

        // 0 이하·소수·빈 값은 서버에 보내지 않고 바로 안내한다.
        const invalid = order.items.find((item) => !isValidQuantity(quantities[item.productId]))
        if (invalid) {
            setError(`${invalid.name}: 수량은 1 ~ ${MAX_QUANTITY}개로 입력해주세요. 상품을 빼려면 주문을 취소해 주세요.`)
            return
        }

        setSubmitting(true)
        try {
            await onSubmit({
                address,
                postcode,
                items: order.items.map((item) => ({
                    productId: item.productId,
                    quantity: quantities[item.productId] === '' ? null : Number(quantities[item.productId]),
                })),
            })
        } catch (err) {
            setError(err.message)
            setSubmitting(false)
        }
    }

    return (
        // 저장 중에는 바깥을 눌러도 닫히지 않는다. (닫히면 실패 메시지를 보여 줄 곳이 없다)
        <div className="modal-backdrop" onClick={submitting ? undefined : onClose}>
            <div className="modal" role="dialog" aria-modal="true" aria-labelledby="order-edit-title" onClick={(e) => e.stopPropagation()}>
                <h2 id="order-edit-title">주문 수정 (주문번호 {order.orderId})</h2>

                {/* 서버 검증 메시지를 그대로 보여 주려고 브라우저 검증은 끈다 */}
                <form onSubmit={handleSubmit} noValidate>
                    <label>
                        주소
                        <input value={address} onChange={(e) => setAddress(e.target.value)} maxLength={255} autoFocus />
                    </label>
                    <label>
                        우편번호
                        <input value={postcode} onChange={(e) => setPostcode(e.target.value)} maxLength={255} />
                    </label>

                    {order.items.map((item) => (
                        <label key={item.productId}>
                            {item.name} 수량
                            <input
                                type="number"
                                min={1}
                                max={MAX_QUANTITY}
                                step={1}
                                value={quantities[item.productId]}
                                onChange={(e) => changeQuantity(item.productId, e.target.value)}
                                aria-describedby={`quantity-hint-${item.productId}`}
                            />
                            {isMinOrBelow(quantities[item.productId]) && (
                                <span id={`quantity-hint-${item.productId}`} className="field-hint">
                                    주문 상품은 최소 1개여야 합니다. 상품을 빼려면 주문을 취소해 주세요.
                                </span>
                            )}
                            {isMaxOrAbove(quantities[item.productId]) && (
                                <span id={`quantity-hint-${item.productId}`} className="field-hint">
                                    한 상품은 최대 {MAX_QUANTITY}개까지 주문할 수 있습니다.
                                </span>
                            )}
                        </label>
                    ))}

                    {error && <p className="error-message" role="alert">{error}</p>}

                    <div className="modal-actions">
                        <button type="button" onClick={onClose} disabled={submitting}>닫기</button>
                        <button type="submit" className="primary" disabled={submitting}>
                            {submitting ? '저장 중...' : '수정'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}
