import { NavLink, Outlet } from 'react-router-dom'
import './Layout.css'

// 고객 화면 공통 레이아웃: 고객 메뉴만 보여 준다.
export default function CustomerLayout() {
    return (
        <div className="layout">
            <header className="layout-header">
                <NavLink to="/" className="layout-logo">Grids & Circles</NavLink>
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
