import { useState } from 'react'

const EMPTY_FORM = { name: '', category: '', price: '', description: '' }

// 등록과 수정에 같이 쓰는 모달. product가 있으면 수정, 없으면 등록.
export default function ProductFormModal({ product, onSubmit, onClose }) {
    const isEdit = Boolean(product)
    const [form, setForm] = useState(() =>
        product
            ? { name: product.name, category: product.category, price: String(product.price), description: product.description ?? '' }
            : EMPTY_FORM,
    )
    const [error, setError] = useState('')
    const [submitting, setSubmitting] = useState(false)

    const handleChange = (e) => {
        const { name, value } = e.target
        setForm((prev) => ({ ...prev, [name]: value }))
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError('')
        setSubmitting(true)
        try {
            await onSubmit({ ...form, price: form.price === '' ? null : Number(form.price) })
        } catch (err) {
            setError(err.message)
            setSubmitting(false)
        }
    }

    return (
        <div className="modal-backdrop" onClick={onClose}>
            <div className="modal" role="dialog" aria-modal="true" aria-labelledby="product-form-title" onClick={(e) => e.stopPropagation()}>
                <p className="modal-eyebrow">{isEdit ? 'Edit Product' : 'New Product'}</p>
                <h2 id="product-form-title">{isEdit ? `상품 수정 (ID ${product.id})` : '상품 등록'}</h2>

                {/* 서버 검증 메시지를 그대로 보여 주려고 브라우저 검증은 끈다 */}
                <form onSubmit={handleSubmit} noValidate>
                    <label>
                        상품명
                        <input name="name" value={form.name} onChange={handleChange} autoFocus />
                    </label>
                    <label>
                        카테고리
                        <input name="category" value={form.category} onChange={handleChange} />
                    </label>
                    <label>
                        가격
                        <input name="price" type="number" value={form.price} onChange={handleChange} />
                    </label>
                    <label>
                        설명
                        <textarea name="description" rows={3} value={form.description} onChange={handleChange} />
                    </label>

                    {error && <p className="error-message" role="alert">{error}</p>}

                    <div className="modal-actions">
                        <button type="button" onClick={onClose} disabled={submitting}>취소</button>
                        <button type="submit" className="primary" disabled={submitting}>
                            {submitting ? '저장 중...' : isEdit ? '수정' : '등록'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}
