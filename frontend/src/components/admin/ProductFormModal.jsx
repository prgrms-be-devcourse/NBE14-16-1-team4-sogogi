import { useState } from 'react'
import '../Modal.css'

const EMPTY_FORM = { name: '', category: '', price: '', description: '' }
const DESCRIPTION_MAX = 2000 // 백엔드 ProductRequest @Size(max = 2000)과 맞춘다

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
            <div className="modal modal--wide" role="dialog" aria-modal="true" aria-labelledby="product-form-title" onClick={(e) => e.stopPropagation()}>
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
                        <span className="label-row">
                            상세설명
                            {/* 서버 검증과 같은 2000자 기준. 넘으면 빨갛게 표시하고 저장 시 서버 메시지를 보여 준다. */}
                            <span
                                className={`char-count${form.description.length > DESCRIPTION_MAX ? ' char-count--over' : ''}`}
                                aria-live="polite"
                            >
                                {form.description.length.toLocaleString()} / {DESCRIPTION_MAX.toLocaleString()}
                            </span>
                        </span>
                        <textarea
                            name="description"
                            rows={10}
                            value={form.description}
                            onChange={handleChange}
                            placeholder={'산지, 향미, 로스팅 정도, 추천 추출법 등을 적어 주세요.\n줄바꿈은 그대로 고객 화면에 보입니다.'}
                        />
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
