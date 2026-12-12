import { useState } from 'react'
import { Outlet, useNavigate } from 'react-router-dom'
import AdminSidebar from './AdminSidebar'
import AdminFooter from './AdminFooter'
import { LogOut, ShieldCheck, Menu } from 'lucide-react'
import './AdminLayout.css'

function AdminLayout() {
    const navigate = useNavigate()
    const [menuOpen, setMenuOpen] = useState(false)

    const getStoredValue = (key) =>
        localStorage.getItem(key) || sessionStorage.getItem(key)

    const adminName = getStoredValue('buddyFirstName') || 'Administrator'

    const handleLogout = async () => {
        const refreshToken = getStoredValue('buddyRefreshToken')
        const accessToken = getStoredValue('buddyAccessToken')

        try {
            if (refreshToken) {
                await fetch('/api/auth/logout', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
                    },
                    body: JSON.stringify({ refreshToken }),
                })
            }
        } catch (error) {
            console.error('Logout request failed:', error)
        } finally {
            const keys = [
                'buddyAccessToken', 'buddyRefreshToken', 'buddyEmail',
                'buddyFirstName', 'buddyLastName', 'buddyRoles',
            ]

            keys.forEach((key) => {
                localStorage.removeItem(key)
                sessionStorage.removeItem(key)
            })

            window.dispatchEvent(new Event('buddy-auth-changed'))
            navigate('/login', { replace: true })
        }
    }

    return (
        <div className="admin-workspace">
            <AdminSidebar
                open={menuOpen}
                onClose={() => setMenuOpen(false)}
            />

            <div className="admin-workspace-main">
                <header className="admin-topbar">
                    <button
                        type="button"
                        className="admin-mobile-menu"
                        onClick={() => setMenuOpen(true)}
                        aria-label="Open admin navigation"
                    >
                        <Menu size={22} />
                    </button>

                    <div className="admin-topbar-brand">
                        <ShieldCheck size={19} />
                        <div>
                            <strong>Buddy Administration</strong>
                            <span>Platform control center</span>
                        </div>
                    </div>

                    <div className="admin-topbar-user">
                        <div className="admin-user-avatar">
                            {adminName.charAt(0).toUpperCase()}
                        </div>
                        <div className="admin-user-details">
                            <strong>{adminName}</strong>
                            <span>Administrator</span>
                        </div>
                        <button
                            type="button"
                            className="admin-logout-button"
                            onClick={handleLogout}
                        >
                            <LogOut size={16} />
                            <span>Log out</span>
                        </button>
                    </div>
                </header>

                <main className="admin-workspace-content">
                    <Outlet />
                </main>

                <AdminFooter />
            </div>
        </div>
    )
}

export default AdminLayout