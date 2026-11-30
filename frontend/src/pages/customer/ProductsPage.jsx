import { useEffect, useState } from 'react'
import { getProducts } from '../../api/productApi.js'
import { createOrder } from '../../api/orderApi.js'
import ProductList from '../../components/ProductList.jsx'
import CartSummary from '../../components/CartSummary.jsx'
import OrderForm from '../../components/OrderForm.jsx'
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

    const increase = (productId) => {
        setCart((prev) => prev.map((item) =>
            item.product.id === productId ? { ...item, quantity: item.quantity + 1 } : item))
    }

    // 1개에서 줄이면 목록에서 뺀다.
    const decrease = (productId) => {
        setCart((prev) => prev
            .map((item) => item.product.id === productId ? { ...item, quantity: item.quantity - 1 } : item)
            .filter((item) => item.quantity > 0))
    }

    const remove = (productId) => {
        setCart((prev) => prev.filter((item) => item.product.id !== productId))
    }

    // 주문 성공 시 장바구니를 비우고, 서버가 돌려준 주문을 OrderForm에 넘긴다.
    const handleOrder = async (form) => {
        const order = await createOrder({
            ...form,
            items: cart.map(({ product, quantity }) => ({ productId: product.id, quantity })),
        })
        setCart([])
        return order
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
                <CartSummary cart={cart} onIncrease={increase} onDecrease={decrease} onRemove={remove} />
                <OrderForm disabled={cart.length === 0} onSubmit={handleOrder} />
            </aside>
        </div>
    )
}
