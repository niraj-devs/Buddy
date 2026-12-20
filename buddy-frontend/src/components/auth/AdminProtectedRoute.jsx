import { Navigate, Outlet } from 'react-router-dom'
import { useEffect } from 'react'
import { getAuthToken, isAuthenticated, hasRole, clearAuth } from '../../services/authTokenService'

function AdminProtectedRoute() {
    useEffect(() => {
        // Check authentication on mount
        if (!isAuthenticated()) {
            clearAuth()
        }
    }, [])

    const accessToken = getAuthToken()

    if (!accessToken) {
        return <Navigate to="/login" replace />
    }

    // Check for ADMIN role
    if (!hasRole('ADMIN')) {
        return <Navigate to="/dashboard" replace />
    }

    return <Outlet />
}

export default AdminProtectedRoute