import { NavLink, Outlet } from 'react-router-dom'
import './Layout.css'

// 고객 화면 공통 레이아웃: 고객 메뉴만 보여 준다.
export default function CustomerLayout() {
    return (
        <div className="layout">
            <div className="layout-topbar">
                <span>Single Origin Coffee Beans</span>
                <span>오후 2시 이전 주문은 당일 배송 시작</span>
            </div>
            <header className="layout-header">
                <NavLink to="/" className="layout-logo">
                    <img className="layout-logo-img" src="/logo-wordmark.svg" alt="Grids & Circles" />
                </NavLink>
                <nav className="layout-nav">
                    {/* end: "/"가 모든 주소에서 활성화되지 않도록 정확히 "/"일 때만 */}
                    <NavLink to="/" end>주문하기</NavLink>
                    <NavLink to="/orders">내 주문</NavLink>
                </nav>
            </header>
            <main className="layout-main">
                <Outlet />
            </main>
        </div>
    )
}
