// 장바구니 목록. 수량 +/-, 빼기, 총금액을 보여 준다. 상태 변경은 부모(ProductsPage)가 한다.
export default function CartSummary({ cart, onIncrease, onDecrease, onRemove }) {
    if (cart.length === 0) {
        return <p className="empty">담은 상품이 없습니다.</p>
    }

    const totalPrice = cart.reduce((sum, item) => sum + item.product.price * item.quantity, 0)

    return (
        <>
            <ul className="cart-list">
                {cart.map(({ product, quantity }) => (
                    <li key={product.id} className="cart-item">
                        <span className="cart-name">{product.name}</span>
                        <div className="cart-quantity">
                            <button type="button" onClick={() => onDecrease(product.id)} aria-label={`${product.name} 수량 줄이기`}>-</button>
                            <span>{quantity}</span>
                            <button type="button" onClick={() => onIncrease(product.id)} aria-label={`${product.name} 수량 늘리기`}>+</button>
                        </div>
                        <span className="cart-price">{(product.price * quantity).toLocaleString()}원</span>
                        <button type="button" onClick={() => onRemove(product.id)} aria-label={`${product.name} 빼기`}>x</button>
                    </li>
                ))}
            </ul>
            <p className="cart-total">
                총금액 <strong>{totalPrice.toLocaleString()}원</strong>
            </p>
        </>
    )
}
