import { Routes, Route, Navigate } from 'react-router-dom'
import CustomerLayout from './components/layout/CustomerLayout.jsx'
import AdminLayout from './components/layout/AdminLayout.jsx'
import ProductsPage from './pages/customer/ProductsPage.jsx'
import OrdersPage from './pages/customer/OrdersPage.jsx'
import AdminProductsPage from './pages/admin/AdminProductsPage.jsx'
import AdminOrdersPage from './pages/admin/AdminOrdersPage.jsx'

export default function App() {
    return (
        <Routes>
            {/* 고객 화면 */}
            <Route element={<CustomerLayout />}>
                <Route path="/" element={<ProductsPage />} />
                <Route path="/orders" element={<OrdersPage />} />
            </Route>

            {/* 관리자 화면 (/admin 으로 들어오면 상품 관리로 이동) */}
            <Route path="/admin" element={<AdminLayout />}>
                <Route index element={<Navigate to="products" replace />} />
                <Route path="products" element={<AdminProductsPage />} />
                <Route path="orders" element={<AdminOrdersPage />} />
            </Route>

            {/* 없는 주소는 고객 메인으로 */}
            <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
    )
}
