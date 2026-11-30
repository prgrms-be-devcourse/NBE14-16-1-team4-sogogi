import { useEffect, useState } from 'react'
import { getProducts, createProduct, updateProduct, deleteProduct } from '../../api/productApi.js'
import ProductFormModal from '../../components/admin/ProductFormModal.jsx'
import ConfirmDialog from '../../components/admin/ConfirmDialog.jsx'
import './AdminProductsPage.css'

export default function AdminProductsPage() {
    const [products, setProducts] = useState([])
    const [loading, setLoading] = useState(true)
    const [loadError, setLoadError] = useState('')
    // { type: 'create' } | { type: 'edit', product } | { type: 'delete', product } | null
    const [dialog, setDialog] = useState(null)

    useEffect(() => {
        getProducts()
            .then(setProducts)
            .catch((err) => setLoadError(err.message))
            .finally(() => setLoading(false))
    }, [])

    const closeDialog = () => setDialog(null)

    const handleCreate = async (input) => {
        const created = await createProduct(input)
        setProducts((prev) => [...prev, created])
        closeDialog()
    }

    const handleUpdate = async (input) => {
        const updated = await updateProduct(dialog.product.id, input)
        setProducts((prev) => prev.map((p) => (p.id === updated.id ? updated : p)))
        closeDialog()
    }

    const handleDelete = async () => {
        const { id } = dialog.product
        await deleteProduct(id)
        setProducts((prev) => prev.filter((p) => p.id !== id))
        closeDialog()
    }

    return (
        <section className="admin-products">
            <div className="admin-products__header">
                <h1>상품 관리</h1>
                <button type="button" className="primary" onClick={() => setDialog({ type: 'create' })}>
                    + 상품 등록
                </button>
            </div>

            {loadError && <p className="error-message" role="alert">{loadError}</p>}

            <table className="admin-table">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>상품명</th>
                        <th>카테고리</th>
                        <th className="num">가격</th>
                        <th>관리</th>
                    </tr>
                </thead>
                <tbody>
                    {loading ? (
                        <tr><td colSpan={5} className="empty">불러오는 중...</td></tr>
                    ) : products.length === 0 ? (
                        <tr><td colSpan={5} className="empty">등록된 상품이 없습니다.</td></tr>
                    ) : (
                        products.map((product) => (
                            <tr key={product.id}>
                                <td>{product.id}</td>
                                <td>{product.name}</td>
                                <td>{product.category}</td>
                                <td className="num">{product.price.toLocaleString()}원</td>
                                <td className="actions">
                                    <button type="button" onClick={() => setDialog({ type: 'edit', product })}>수정</button>
                                    <button type="button" className="danger" onClick={() => setDialog({ type: 'delete', product })}>삭제</button>
                                </td>
                            </tr>
                        ))
                    )}
                </tbody>
            </table>

            {dialog?.type === 'create' && <ProductFormModal onSubmit={handleCreate} onClose={closeDialog} />}

            {dialog?.type === 'edit' && (
                <ProductFormModal product={dialog.product} onSubmit={handleUpdate} onClose={closeDialog} />
            )}

            {dialog?.type === 'delete' && (
                <ConfirmDialog
                    title="상품 삭제"
                    message={`'${dialog.product.name}' 상품을 삭제할까요? 삭제하면 되돌릴 수 없습니다.`}
                    confirmLabel="삭제"
                    onConfirm={handleDelete}
                    onClose={closeDialog}
                />
            )}
        </section>
    )
}
