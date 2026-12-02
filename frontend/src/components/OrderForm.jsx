import { useState } from 'react'

const EMPTY_FORM = { email: '', address: '', postcode: '' }
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

// 주문 폼. 입력·프론트 검증·결과 메시지를 관리하고, 실제 주문은 onSubmit(부모)에 맡긴다.
// 요청 중 상태(submitting)는 장바구니도 함께 막아야 해서 부모(ProductsPage)가 관리한다.
export default function OrderForm({ disabled, submitting, onSubmit }) {
    const [form, setForm] = useState(EMPTY_FORM)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')

    const handleChange = (e) => {
        const { name, value } = e.target
        setForm((prev) => ({ ...prev, [name]: value }))
    }

    // 서버에 보내기 전에 프론트에서 막을 수 있는 실수를 먼저 알려 준다.
    const validate = (input) => {
        if (!input.email || !input.address || !input.postcode) {
            return '이메일, 주소, 우편번호를 모두 입력해 주세요.'
        }
        if (!EMAIL_PATTERN.test(input.email)) {
            return '이메일 형식이 올바르지 않습니다.'
        }
        return ''
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError('')
        setSuccess('')

        // 검사한 값과 보내는 값이 같도록, 앞뒤 공백을 한 번 제거한 값으로 검사와 전송을 모두 한다.
        const trimmed = {
            email: form.email.trim(),
            address: form.address.trim(),
            postcode: form.postcode.trim(),
        }

        const message = validate(trimmed)
        if (message) {
            setError(message)
            return
        }

        try {
            const order = await onSubmit(trimmed)
            setSuccess(`주문이 완료되었습니다. (주문번호 ${order.orderId}, 배송일 ${order.deliveryDate})`)
            setForm(EMPTY_FORM)
        } catch (err) {
            setError(err.message)   // 서버 메시지 (400 입력 오류, 404 없는 상품 등)
        }
    }

    return (
        <form className="order-form" onSubmit={handleSubmit} noValidate>
            <label>
                이메일
                <input name="email" type="email" value={form.email} onChange={handleChange} maxLength={255} />
            </label>
            <label>
                주소
                <input name="address" value={form.address} onChange={handleChange} maxLength={255} />
            </label>
            <label>
                우편번호
                <input name="postcode" value={form.postcode} onChange={handleChange} maxLength={255} />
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
