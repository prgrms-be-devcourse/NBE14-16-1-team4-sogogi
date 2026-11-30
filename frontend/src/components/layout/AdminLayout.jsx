import { NavLink, Outlet } from 'react-router-dom'
import './Layout.css'

// 관리자 화면 공통 레이아웃: 관리자 메뉴만 보여 주고, 상단 색으로 관리자 화면임을 구분한다.
// 인증은 과제 범위(회원가입 없음) 밖이라 넣지 않았다. 주소(/admin)로 들어온다.
export default function AdminLayout() {
    return (
        <div className="layout">
            <div className="layout-topbar">
                <span>Back Office · 관리자 모드</span>
                <NavLink to="/" className="layout-exit">고객 화면으로 →</NavLink>
            </div>
            <header className="layout-header admin">
                <NavLink to="/admin/products" className="layout-logo">
                    <img className="layout-logo-img" src="/logo-wordmark.svg" alt="Grids & Circles" />
                    <span className="admin-badge">관리자</span>
                </NavLink>
                <nav className="layout-nav">
                    <NavLink to="/admin/products">상품 관리</NavLink>
                    <NavLink to="/admin/orders">주문 관리</NavLink>
                </nav>
            </header>
            <main className="layout-main">
                <Outlet />
            </main>
        </div>
    )
}
