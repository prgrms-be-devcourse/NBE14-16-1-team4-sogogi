// 상품 API (현재는 목업)
// 실제 API와 연동할 때는 각 함수 본문만 client 호출로 바꾸면 된다. 화면 코드는 그대로 둔다.
//   getProducts    → client.get('/products').then((res) => res.data)
//   createProduct  → client.post('/products', product).then((res) => res.data)
//   updateProduct  → client.put(`/products/${id}`, product).then((res) => res.data)
//   deleteProduct  → client.delete(`/products/${id}`)
// 실패 시에는 client 인터셉터처럼 서버 message를 담은 Error를 던진다.

import { products as mockProducts } from '../mocks/products.js'
import { orders as mockOrders } from '../mocks/orders.js'

let products = structuredClone(mockProducts)
let nextId = Math.max(0, ...products.map((p) => p.id)) + 1

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms))

// 백엔드 ProductRequest 검증 규칙과 같은 메시지 (400)
function validate({ name, category, price, description }) {
    if (!name?.trim()) return '상품명은 필수입니다.'
    if (name.length > 255) return '상품명은 255자 이하여야 합니다.'
    if (!category?.trim()) return '카테고리는 필수입니다.'
    if (category.length > 255) return '카테고리는 255자 이하여야 합니다.'
    if (price === null || price === undefined || price === '') return '가격은 필수입니다.'
    if (!Number.isInteger(Number(price))) return 'price: 올바르지 않은 값입니다.'
    if (Number(price) <= 0) return '가격은 0보다 커야 합니다.'
    if (description && description.length > 255) return '설명은 255자 이하여야 합니다.'
    return null
}

function findOrThrow(id) {
    const product = products.find((p) => p.id === id)
    if (!product) throw new Error(`존재하지 않는 상품입니다. id=${id}`) // 404
    return product
}

function toProduct(id, { name, category, price, description }) {
    return { id, name: name.trim(), category: category.trim(), price: Number(price), description: description ?? '' }
}

export async function getProducts() {
    await delay()
    return structuredClone(products)
}

export async function createProduct(input) {
    await delay()
    const error = validate(input)
    if (error) throw new Error(error)
    const product = toProduct(nextId++, input)
    products = [...products, product]
    return structuredClone(product)
}

export async function updateProduct(id, input) {
    await delay()
    findOrThrow(id)
    const error = validate(input)
    if (error) throw new Error(error)
    const product = toProduct(id, input)
    products = products.map((p) => (p.id === id ? product : p))
    return structuredClone(product)
}

export async function deleteProduct(id) {
    await delay()
    findOrThrow(id)
    // 백엔드와 같이 주문 이력이 있으면 삭제 불가 (409)
    const hasOrders = mockOrders.some((order) => order.items.some((item) => item.productId === id))
    if (hasOrders) throw new Error(`주문 이력이 있는 상품은 삭제할 수 없습니다. id=${id}`)
    products = products.filter((p) => p.id !== id)
}
