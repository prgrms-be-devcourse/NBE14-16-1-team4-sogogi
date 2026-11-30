// 상품 목록. 상품 데이터와 "추가" 클릭 시 할 일을 받아서 그리기만 한다.
// disabled: 주문 요청 중에는 장바구니에 담지 못하게 버튼을 막는다.
export default function ProductList({ products, onAdd, disabled }) {
    if (products.length === 0) {
        return <p className="empty">등록된 상품이 없습니다.</p>
    }

    return (
        <ul className="product-list">
            {products.map((product) => (
                <li key={product.id} className="product-item">
                    <div className="product-image">사진</div>
                    <div className="product-info">
                        <span className="product-category">{product.category}</span>
                        <strong>{product.name}</strong>
                    </div>
                    <span className="product-price">{product.price.toLocaleString()}원</span>
                    <button type="button" onClick={() => onAdd(product)} disabled={disabled}>추가</button>
                </li>
            ))}
        </ul>
    )
}
