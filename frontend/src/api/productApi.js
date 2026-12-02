// 상품 API (백엔드 ProductController: /api/products)
// 실패하면 client 인터셉터가 서버 message(400, 404, 409 등)를 담은 Error를 던진다.

import client from './client.js'

export function getProducts() {
    return client.get('/products').then((res) => res.data)
}

export function createProduct(product) {
    return client.post('/products', product).then((res) => res.data)
}

export function updateProduct(id, product) {
    return client.put(`/products/${id}`, product).then((res) => res.data)
}

export function deleteProduct(id) {
    return client.delete(`/products/${id}`)
}
