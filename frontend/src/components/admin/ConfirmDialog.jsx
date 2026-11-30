import { useState } from 'react'

export default function ConfirmDialog({ title, message, confirmLabel = '확인', onConfirm, onClose }) {
    const [error, setError] = useState('')
    const [pending, setPending] = useState(false)

    const handleConfirm = async () => {
        setError('')
        setPending(true)
        try {
            await onConfirm()
        } catch (err) {
            setError(err.message)
            setPending(false)
        }
    }

    return (
        <div className="modal-backdrop" onClick={onClose}>
            <div className="modal" role="alertdialog" aria-modal="true" aria-labelledby="confirm-title" onClick={(e) => e.stopPropagation()}>
                <h2 id="confirm-title">{title}</h2>
                <p>{message}</p>

                {error && <p className="error-message" role="alert">{error}</p>}

                <div className="modal-actions">
                    <button type="button" onClick={onClose} disabled={pending}>취소</button>
                    <button type="button" className="danger" onClick={handleConfirm} disabled={pending}>
                        {pending ? '처리 중...' : confirmLabel}
                    </button>
                </div>
            </div>
        </div>
    )
}
