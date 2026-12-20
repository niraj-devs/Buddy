import { Navigate, Outlet } from 'react-router-dom'
import { useEffect } from 'react'
import { getAuthToken, isAuthenticated, clearAuth } from '../../services/authTokenService'

function ProtectedRoute() {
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

    return <Outlet />
}

export default ProtectedRoute