// 장바구니 목록. 수량 +/- 또는 직접 입력, 빼기, 총금액을 보여 준다. 상태 변경은 부모(ProductsPage)가 한다.
// disabled: 주문 요청 중에는 장바구니를 바꾸지 못하게 막는다.
import { MAX_QUANTITY } from '../constants/order.js'

export default function CartSummary({ cart, onIncrease, onDecrease, onChangeQuantity, onBlurQuantity, onRemove, disabled }) {
    if (cart.length === 0) {
        return <p className="empty">담은 상품이 없습니다.</p>
    }

    // 입력 중 빈 값('')은 0개로 계산한다.
    const totalPrice = cart.reduce((sum, item) => sum + item.product.price * (Number(item.quantity) || 0), 0)

    return (
        <>
            <ul className="cart-list">
                {cart.map(({ product, quantity }) => (
                    <li key={product.id} className="cart-item">
                        <span className="cart-name">{product.name}</span>
                        <div className="cart-quantity">
                            <button type="button" onClick={() => onDecrease(product.id)} disabled={disabled} aria-label={`${product.name} 수량 줄이기`}>-</button>
                            <input
                                type="text"
                                inputMode="numeric"
                                maxLength={String(MAX_QUANTITY).length}
                                value={quantity}
                                onChange={(e) => onChangeQuantity(product.id, e.target.value)}
                                onBlur={() => onBlurQuantity(product.id)}
                                disabled={disabled}
                                aria-label={`${product.name} 수량`}
                            />
                            <button type="button" onClick={() => onIncrease(product.id)} disabled={disabled || Number(quantity) >= MAX_QUANTITY} aria-label={`${product.name} 수량 늘리기`}>+</button>
                        </div>
                        {Number(quantity) >= MAX_QUANTITY && (
                            <span className="cart-limit">최대 {MAX_QUANTITY}개까지 주문할 수 있어요.</span>
                        )}
                        <span className="cart-price">{(product.price * (Number(quantity) || 0)).toLocaleString()}원</span>
                        <button type="button" className="cart-remove" onClick={() => onRemove(product.id)} disabled={disabled} aria-label={`${product.name} 빼기`}>×</button>
                    </li>
                ))}
            </ul>
            <p className="cart-total">
                총금액 <strong>{totalPrice.toLocaleString()}원</strong>
            </p>
        </>
    )
}