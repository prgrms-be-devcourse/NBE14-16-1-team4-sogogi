// 주문 API (백엔드 OrderController: /api/orders)
// 실패하면 client 인터셉터가 서버 message(400, 404, 409 등)를 담은 Error를 던진다.

import client from './client.js'

export function getOrders(email) {
    return client.get('/orders', { params: { email } }).then((res) => res.data)
}

export function updateOrder(id, order) {
    return client.put(`/orders/${id}`, order).then((res) => res.data)
}

export function cancelOrder(id) {
    return client.delete(`/orders/${id}`).then((res) => res.data)
}

export function createOrder(order) {
    return client.post('/orders', order).then((res) => res.data)
}

// 관리자 주문 API (백엔드 AdminOrderController: /api/admin/orders)

export function getAdminOrders(deliveryDate) {
    return client.get('/admin/orders', { params: { deliveryDate } }).then((res) => res.data)
}

export function changeOrderStatus(id, status) {
    return client.put(`/admin/orders/${id}/status`, { status }).then((res) => res.data)
}
