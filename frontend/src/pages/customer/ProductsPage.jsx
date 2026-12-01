import { useEffect, useState } from 'react'
import { getProducts } from '../../api/productApi.js'
import { createOrder } from '../../api/orderApi.js'
import ProductList from '../../components/ProductList.jsx'
import ProductDetailModal from '../../components/ProductDetailModal.jsx'
import CartSummary from '../../components/CartSummary.jsx'
import OrderForm from '../../components/OrderForm.jsx'
import './ProductsPage.css'

export default function ProductsPage() {
    const [products, setProducts] = useState([])   // 서버에서 받은 상품 목록
    const [loading, setLoading] = useState(true)   // 불러오는 중인지
    const [error, setError] = useState('')         // 에러 메시지
    const [cart, setCart] = useState([])           // 장바구니: [{ product, quantity }]
    const [ordering, setOrdering] = useState(false) // 주문 요청 중인지 (요청 중에는 장바구니 수정을 막는다)
    const [selected, setSelected] = useState(null)  // 상세설명 모달로 보고 있는 상품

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
    // 요청 중에는 장바구니를 바꾸지 못하게 막아, 보낸 주문 내용과 비우는 장바구니가 어긋나지 않게 한다.
    const handleOrder = async (form) => {
        setOrdering(true)
        try {
            const order = await createOrder({
                ...form,
                items: cart.map(({ product, quantity }) => ({ productId: product.id, quantity })),
            })
            setCart([])
            return order
        } finally {
            setOrdering(false)
        }
    }

    return (
        <div className="order-page">
            {/* 상단 배너: 격자 무늬 + 동그라미 (카페 이름 Grids & Circles) */}
            <section className="hero">
                <div className="hero-text">
                    <p className="hero-eyebrow">Grids &amp; Circles · Single Origin</p>
                    <h1>산지의 개성을 그대로 담은 원두</h1>
                    <p>
                        오후 2시 전 주문은 당일, 이후 주문은 다음 날 배송이 시작돼요.
                        <br />
                        같은 날 여러 번 주문해도 한 번에 모아 보내 드려요.
                    </p>
                </div>
                <img className="hero-bean" src="/images/products/default.svg" alt="" />
            </section>

            <section>
                <h2>상품 목록</h2>
                {loading && <p className="empty">상품을 불러오는 중...</p>}
                {error && <p className="error-message" role="alert">{error}</p>}
                {!loading && !error && <ProductList products={products} onAdd={addToCart} onSelect={setSelected} disabled={ordering} />}
            </section>

            {/* 제목은 카드 밖에 두어 왼쪽 '상품 목록'과 제목·카드 높이를 맞춘다. */}
            <aside className="order-summary-col">
                <h2>주문 요약</h2>
                <div className="order-summary">
                    <CartSummary cart={cart} onIncrease={increase} onDecrease={decrease} onRemove={remove} disabled={ordering} />
                    <OrderForm disabled={cart.length === 0} submitting={ordering} onSubmit={handleOrder} />
                </div>
            </aside>

            {/* 상세설명 모달: 페이지 이동 없이 띄워서 장바구니가 그대로 유지된다. */}
            {selected && (
                <ProductDetailModal
                    product={selected}
                    onAdd={addToCart}
                    onClose={() => setSelected(null)}
                    disabled={ordering}
                />
            )}
        </div>
    )
}
