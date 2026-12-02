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

// 검색 + 페이징. 빈 값은 보내지 않는다(빈 조건 = 전체).
// params: { deliveryDate, productName, startDate, endDate, status, page, size, sort }
// 응답: { content, page, size, totalElements, totalPages }
export function getAdminOrders(params) {
    const cleaned = Object.fromEntries(
        Object.entries(params).filter(([, value]) => value !== '' && value != null),
    )
    return client.get('/admin/orders', { params: cleaned }).then((res) => res.data)
}

export function changeOrderStatus(id, status) {
    return client.put(`/admin/orders/${id}/status`, { status }).then((res) => res.data)
}
