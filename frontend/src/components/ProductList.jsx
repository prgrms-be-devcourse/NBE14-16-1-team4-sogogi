import { productImage } from '../utils/productImage.js'

// 상품 목록. 상품 데이터와 "추가" 클릭 시 할 일을 받아서 그리기만 한다.
// disabled: 주문 요청 중에는 장바구니에 담지 못하게 버튼을 막는다.
// onSelect: 이미지·이름을 누르면 상세설명 모달을 열도록 상위에 알린다.
// isMaxed: 이미 최대 수량을 담은 상품이면 「추가」 버튼을 막는다.
export default function ProductList({ products, onAdd, onSelect, isMaxed, disabled }) {
    if (products.length === 0) {
        return <p className="empty">등록된 상품이 없습니다.</p>
    }

    return (
        <ul className="product-list">
            {products.map((product) => (
                <li key={product.id} className="product-item">
                    <button
                        type="button"
                        className="product-link"
                        onClick={() => onSelect(product)}
                        aria-label={`${product.name} 상세설명 보기`}
                    >
                        <img className="product-image" src={productImage(product.id)} alt="" />
                    </button>
                    <div className="product-info">
                        <span className="product-category">{product.category}</span>
                        <button type="button" className="product-link product-name" onClick={() => onSelect(product)}>
                            {product.name}
                        </button>
                    </div>
                    <span className="product-price">{product.price.toLocaleString()}원</span>
                    <button
                        type="button"
                        onClick={() => onAdd(product)}
                        disabled={disabled || isMaxed(product.id)}
                        title={isMaxed(product.id) ? '최대 수량까지 담았어요' : undefined}
                    >
                        {isMaxed(product.id) ? '최대 수량' : '추가'}
                    </button>
                </li>
            ))}
        </ul>
    )
}
