import { useEffect, useState } from 'react'
import { getProducts } from '../../api/productApi.js'
import ProductList from '../../components/ProductList.jsx'
import './ProductsPage.css'

export default function ProductsPage() {
    const [products, setProducts] = useState([])   // 서버에서 받은 상품 목록
    const [loading, setLoading] = useState(true)   // 불러오는 중인지
    const [error, setError] = useState('')         // 에러 메시지
    const [cart, setCart] = useState([])           // 장바구니: [{ product, quantity }]

    // 화면이 처음 열릴 때 상품 목록을 한 번 불러온다.
    useEffect(() => {
        getProducts()
            .then(setProducts)
            .catch((err) => setError(err.message))
            .finally(() => setLoading(false))
    }, [])

    // 같은 상품이 이미 있으면 수량 +1, 없으면 새로 담는다.
    const addToCart = (product) => {
        setCart((prev) => {
            const exists = prev.some((item) => item.product.id === product.id)
            if (exists) {
                return prev.map((item) =>
                    item.product.id === product.id
                        ? { ...item, quantity: item.quantity + 1 }
                        : item,
                )
            }
            return [...prev, { product, quantity: 1 }]
        })
    }

    return (
        <div className="order-page">
            <section>
                <h2>상품 목록</h2>
                {loading && <p className="empty">상품을 불러오는 중...</p>}
                {error && <p className="error-message" role="alert">{error}</p>}
                {!loading && !error && <ProductList products={products} onAdd={addToCart} />}
            </section>

            <aside className="order-summary">
                <h2>Summary</h2>
                {/* TODO(#29): 수량 변경, 총금액, 주문 폼, 결제하기 */}
                {cart.length === 0 ? (
                    <p className="empty">담은 상품이 없습니다.</p>
                ) : (
                    <ul>
                        {cart.map((item) => (
                            <li key={item.product.id}>
                                {item.product.name} x {item.quantity}
                            </li>
                        ))}
                    </ul>
                )}
            </aside>
        </div>
    )
}
