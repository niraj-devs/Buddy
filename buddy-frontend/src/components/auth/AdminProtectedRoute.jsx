import { Navigate, Outlet } from 'react-router-dom'

function AdminProtectedRoute() {
    const accessToken =
        localStorage.getItem('buddyAccessToken') ||
        sessionStorage.getItem('buddyAccessToken')

    const storedRoles =
        localStorage.getItem('buddyRoles') ||
        sessionStorage.getItem('buddyRoles')

    let roles = []

    try {
        roles = JSON.parse(storedRoles || '[]')
    } catch {
        roles = []
    }

    if (!accessToken) {
        return <Navigate to="/login" replace />
    }

    if (!Array.isArray(roles) || !roles.includes('ADMIN')) {
        return <Navigate to="/dashboard" replace />
    }

    return <Outlet />
}

export default AdminProtectedRoute