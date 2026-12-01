import { useEffect } from 'react'
import './Modal.css'
import { productImage } from '../utils/productImage.js'

// 고객용 상품 상세 모달. 설명을 보여 주고, 그 자리에서 장바구니에 담을 수 있다.
// 페이지를 옮기지 않으므로 ProductsPage의 장바구니가 그대로 유지된다.
// 설명은 일반 텍스트로만 보여 준다 (줄바꿈은 CSS white-space: pre-line으로 살린다).
export default function ProductDetailModal({ product, onAdd, onClose, disabled, maxed }) {
    // Esc 키로 닫기
    useEffect(() => {
        const handleKeyDown = (e) => {
            if (e.key === 'Escape') onClose()
        }
        window.addEventListener('keydown', handleKeyDown)
        return () => window.removeEventListener('keydown', handleKeyDown)
    }, [onClose])

    const description = product.description?.trim()

    const handleAdd = () => {
        onAdd(product)
        onClose()
    }

    return (
        <div className="modal-backdrop" onClick={onClose}>
            <div
                className="modal product-detail"
                role="dialog"
                aria-modal="true"
                aria-labelledby="product-detail-title"
                onClick={(e) => e.stopPropagation()}
            >
                <div className="product-detail__head">
                    <img className="product-detail__image" src={productImage(product.id)} alt={product.name} />
                    <div>
                        <span className="product-category">{product.category}</span>
                        <h2 id="product-detail-title">{product.name}</h2>
                        <strong className="product-detail__price">{product.price.toLocaleString()}원</strong>
                    </div>
                </div>

                {description
                    ? <p className="product-detail__desc">{description}</p>
                    : <p className="product-detail__desc product-detail__desc--empty">등록된 설명이 없습니다.</p>}

                <div className="modal-actions">
                    <button type="button" onClick={onClose}>닫기</button>
                    <button type="button" className="primary" onClick={handleAdd} disabled={disabled || maxed} autoFocus>
                        {maxed ? '최대 수량까지 담았어요' : '장바구니 담기'}
                    </button>
                </div>
            </div>
        </div>
    )
}
