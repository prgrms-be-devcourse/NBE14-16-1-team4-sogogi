// 페이지 이동 버튼. page는 0부터 시작하지만 화면에는 1부터 보여 준다.
// 페이지가 많으면 현재 페이지 앞뒤로 최대 5개 번호만 보여 준다.
const WINDOW = 5

export default function Pagination({ page, totalPages, onChange }) {
    if (totalPages <= 1) return null

    const start = Math.max(0, Math.min(page - Math.floor(WINDOW / 2), totalPages - WINDOW))
    const end = Math.min(totalPages, start + WINDOW)
    const pages = Array.from({ length: end - start }, (_, i) => start + i)

    return (
        <nav className="pagination" aria-label="페이지 이동">
            <button type="button" onClick={() => onChange(0)} disabled={page === 0} aria-label="첫 페이지">
                «
            </button>
            <button type="button" onClick={() => onChange(page - 1)} disabled={page === 0} aria-label="이전 페이지">
                ‹
            </button>
            {pages.map((p) => (
                <button
                    key={p}
                    type="button"
                    className={p === page ? 'primary' : ''}
                    aria-current={p === page ? 'page' : undefined}
                    onClick={() => onChange(p)}
                >
                    {p + 1}
                </button>
            ))}
            <button
                type="button"
                onClick={() => onChange(page + 1)}
                disabled={page >= totalPages - 1}
                aria-label="다음 페이지"
            >
                ›
            </button>
            <button
                type="button"
                onClick={() => onChange(totalPages - 1)}
                disabled={page >= totalPages - 1}
                aria-label="마지막 페이지"
            >
                »
            </button>
        </nav>
    )
}
