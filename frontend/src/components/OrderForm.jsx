import { useState } from 'react'

const EMPTY_FORM = { email: '', address: '', postcode: '' }
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

// 주문 폼. 입력·프론트 검증·요청 중 상태·결과 메시지를 관리하고, 실제 주문은 onSubmit(부모)에 맡긴다.
export default function OrderForm({ disabled, onSubmit }) {
    const [form, setForm] = useState(EMPTY_FORM)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')
    const [submitting, setSubmitting] = useState(false)

    const handleChange = (e) => {
        const { name, value } = e.target
        setForm((prev) => ({ ...prev, [name]: value }))
    }

    // 서버에 보내기 전에 프론트에서 막을 수 있는 실수를 먼저 알려 준다.
    const validate = () => {
        if (!form.email.trim() || !form.address.trim() || !form.postcode.trim()) {
            return '이메일, 주소, 우편번호를 모두 입력해 주세요.'
        }
        if (!EMAIL_PATTERN.test(form.email.trim())) {
            return '이메일 형식이 올바르지 않습니다.'
        }
        return ''
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError('')
        setSuccess('')

        const message = validate()
        if (message) {
            setError(message)
            return
        }

        setSubmitting(true)   // 요청 중에는 버튼을 막아 주문이 중복되지 않게 한다.
        try {
            const order = await onSubmit(form)
            setSuccess(`주문이 완료되었습니다. (주문번호 ${order.orderId}, 배송일 ${order.deliveryDate})`)
            setForm(EMPTY_FORM)
        } catch (err) {
            setError(err.message)   // 서버 메시지 (400 입력 오류, 404 없는 상품 등)
        } finally {
            setSubmitting(false)
        }
    }

    return (
        <form className="order-form" onSubmit={handleSubmit} noValidate>
            <label>
                이메일
                <input name="email" type="email" value={form.email} onChange={handleChange} />
            </label>
            <label>
                주소
                <input name="address" value={form.address} onChange={handleChange} />
            </label>
            <label>
                우편번호
                <input name="postcode" value={form.postcode} onChange={handleChange} />
            </label>

            <p className="notice">당일 오후 2시 이후의 주문은 다음 날 배송이 시작됩니다.</p>

            {error && <p className="error-message" role="alert">{error}</p>}
            {success && <p className="success-message" role="status">{success}</p>}

            <button type="submit" className="primary" disabled={disabled || submitting}>
                {submitting ? '주문 중...' : '결제하기'}
            </button>
        </form>
    )
}
