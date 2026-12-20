import { apiFetch } from '../services/api'
import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import {
    UserRound,
    ChevronDown,
    Settings,
    LogOut,
    Sun,
    Moon,
    Palette,
    CircleUserRound,
    Menu as MenuIcon,
} from 'lucide-react'
import './Navbar.css'
import WorkspaceMenu from './WorkspaceMenu'

function Navbar() {
    const location = useLocation()
    const navigate = useNavigate()
    const profileRef = useRef(null)

    const isAuthPage =
        location.pathname === '/login' ||
        location.pathname === '/register'
    const isAppPage = ['/dashboard', '/revisions', '/academics', '/skills', '/roadmaps', '/explore', '/opportunities', '/projects', '/settings', '/settings/preferences'].includes(location.pathname)

    const getStoredValue = (key) =>
        localStorage.getItem(key) || sessionStorage.getItem(key)
    const [profileOpen, setProfileOpen] = useState(false)
    const [appearanceOpen, setAppearanceOpen] = useState(false)
    const [menuOpen, setMenuOpen] = useState(false)
    const [navbarHidden, setNavbarHidden] = useState(false)

    useEffect(() => {
        let lastScrollY = window.scrollY

        const handleScroll = () => {
            if (window.innerWidth <= 680) {
                setNavbarHidden(false)
                lastScrollY = window.scrollY
                return
            }

            const currentScrollY = window.scrollY

            if (currentScrollY <= 10) {
                setNavbarHidden(false)
            } else if (currentScrollY > lastScrollY + 6) {
                setNavbarHidden(true)
            } else if (currentScrollY < lastScrollY - 6) {
                setNavbarHidden(false)
            }

            lastScrollY = currentScrollY
        }

        const handleResize = () => {
            if (window.innerWidth <= 680) {
                setNavbarHidden(false)
            }
        }

        window.addEventListener('scroll', handleScroll, { passive: true })
        window.addEventListener('resize', handleResize)

        return () => {
            window.removeEventListener('scroll', handleScroll)
            window.removeEventListener('resize', handleResize)
        }
    }, [])
const [theme, setTheme] = useState(
    localStorage.getItem('buddyTheme') || 'light'
    )

    useEffect(() => {
    const isAppPage = ['/dashboard', '/revisions', '/academics', '/skills', '/roadmaps', '/explore', '/opportunities', '/projects', '/settings', '/settings/preferences'].includes(location.pathname)


    if (isAppPage) {
        localStorage.setItem('buddyTheme', theme)
        document.documentElement.dataset.buddyTheme = theme
    } else {
        delete document.documentElement.dataset.buddyTheme
    }

    return () => {
        delete document.documentElement.dataset.buddyTheme
    }


    }, [theme, location.pathname])
const [firstName, setFirstName] = useState(
        getStoredValue('buddyFirstName') || ''
    )
    const [isLoggedIn, setIsLoggedIn] = useState(
        Boolean(getStoredValue('buddyAccessToken'))
    )
    // Reset the profile menu whenever the route changes.
    useEffect(() => {
        setProfileOpen(false)
        setMenuOpen(false)
    }, [location.pathname])

    // Close the profile menu when clicking outside or pressing Escape.
    useEffect(() => {
        const handleOutsideClick = (event) => {
            if (
                profileRef.current &&
                !profileRef.current.contains(event.target)
            ) {
                setProfileOpen(false)
            }
        }

        const handleEscape = (event) => {
            if (event.key === 'Escape') {
                setProfileOpen(false)
                setMenuOpen(false)
            }
        }

        document.addEventListener('mousedown', handleOutsideClick)
        document.addEventListener('keydown', handleEscape)

        return () => {
            document.removeEventListener('mousedown', handleOutsideClick)
            document.removeEventListener('keydown', handleEscape)
        }
    }, [])

    // Synchronize the workspace bottom menu and Account dropdown.
    useEffect(() => {
        const handleWorkspaceMenu = (event) => {
            setMenuOpen(Boolean(event.detail?.open))
        }

        const handleWorkspaceMenuClosed = () => {
            setMenuOpen(false)
        }

        const handleOpenAccount = () => {
            setMenuOpen(false)
            setProfileOpen(true)
        }

        window.addEventListener('buddy-workspace-menu', handleWorkspaceMenu)
        window.addEventListener('buddy-workspace-menu-closed', handleWorkspaceMenuClosed)
        window.addEventListener('buddy-open-account', handleOpenAccount)

        return () => {
            window.removeEventListener('buddy-workspace-menu', handleWorkspaceMenu)
            window.removeEventListener('buddy-workspace-menu-closed', handleWorkspaceMenuClosed)
            window.removeEventListener('buddy-open-account', handleOpenAccount)
        }
    }, [])
    // Sync authentication state after login or logout.
    useEffect(() => {
        const syncAuthState = () => {
            setIsLoggedIn(Boolean(getStoredValue('buddyAccessToken')))
            setFirstName(getStoredValue('buddyFirstName') || '')
        }

        window.addEventListener('storage', syncAuthState)
        window.addEventListener('buddy-auth-changed', syncAuthState)

        return () => {
            window.removeEventListener('storage', syncAuthState)
            window.removeEventListener('buddy-auth-changed', syncAuthState)
        }
    }, [])

    const handleLogout = async () => {
        const refreshToken = getStoredValue('buddyRefreshToken')

        try {
            if (refreshToken) {
                await apiFetch('/auth/logout', {
                    method: 'POST',
                    body: JSON.stringify({ refreshToken }),
                })
            }
        } catch (error) {
            console.error('Logout request failed:', error)
        } finally {
            const keys = [
                'buddyAccessToken',
                'buddyRefreshToken',
                'buddyEmail',
                'buddyFirstName',
                'buddyLastName',
                'buddyRoles',
            ]

            keys.forEach((key) => {
                localStorage.removeItem(key)
                sessionStorage.removeItem(key)
            })

            setIsLoggedIn(false)
            setFirstName('')
            setProfileOpen(false)

            window.dispatchEvent(new Event('buddy-auth-changed'))
            navigate('/login', { replace: true })
        }
    }

    return (
        <header className={navbarHidden ? "navbar-hidden" : "navbar-visible"}>
            <div className="navbar-container">
                <Link to="/" className="brand" aria-label="Buddy home">
                    <img
                        src="/buddy-logo.png"
                        alt="Buddy"
                        className="brand-logo"
                    />
                </Link>

                {!isLoggedIn && (
                    <nav className="nav-links">
                        <Link to="/#how-it-works">How It Works</Link>
                        <Link to="/#features">Features</Link>
                    </nav>
                )}

                    {isLoggedIn && isAppPage && <WorkspaceMenu />}

                <div className="nav-actions">
                    {isLoggedIn && !isAppPage && (
                        <Link to="/dashboard" className="back-dashboard-btn">
                            <span>←</span>
                            Back to Dashboard
                        </Link>
                    )}
                    {isLoggedIn ? (
                        <div className="profile-wrapper" ref={profileRef}>
<button
                                    type="button"
                                    className="profile-trigger"
                                    onClick={() => setProfileOpen((open) => !open)}
                                    aria-expanded={profileOpen}
                                    aria-haspopup="menu"
                                >
                                    <span className="profile-avatar">
                                        <UserRound size={18} />
                                    </span>
                                    <span className="profile-name">
                                        {firstName || 'My Profile'}
                                    </span>
                                    <ChevronDown
                                        size={16}
                                        className={profileOpen ? 'chevron-open' : ''}
                                    />
                                </button>

                            {isAppPage && (
                               <button
                                   type="button"
                                   className="workspace-navbar-menu-trigger"
                                   aria-expanded={menuOpen}
                                   aria-label={menuOpen ? 'Close workspace menu' : 'Open workspace menu'}
                                   onClick={() => window.dispatchEvent(
                                       new CustomEvent('buddy-workspace-menu', {
                                           detail: { open: !menuOpen }
                                       })
                                   )}
                               >
                                   <MenuIcon size={19} />
                                   <span>Menu</span>
                               </button>
                           )}

                            {profileOpen && (
                                <div className="profile-dropdown" role="menu">
                                    <div className="profile-dropdown-header">
                                        <span className="profile-avatar profile-avatar-large">
                                            <UserRound size={22} />
                                        </span>

                                        <div>
                                            <strong>
                                                {firstName || 'Student'}
                                            </strong>
                                            <p>Your Buddy account</p>
                                        </div>
                                    </div>

                                    <div className="profile-dropdown-divider" />

                                    <Link
                                        to="/settings"
                                        className="profile-menu-item"
                                        role="menuitem"
                                        onClick={() => setProfileOpen(false)}
                                    >
                                        <CircleUserRound size={17} />
                                        Profile
                                    </Link>

                                    <Link
                                        to="/settings/preferences"
                                        className="profile-menu-item"
                                        role="menuitem"
                                        onClick={() => {
                                            setProfileOpen(false)
                                            setAppearanceOpen(false)
                                        }}
                                    >
                                        <Settings size={17} />
                                        Settings
                                    </Link>
                                    <button
                                    type="button"
                                    className="profile-menu-item"
                                    aria-expanded={appearanceOpen}
                                    onClick={() => setAppearanceOpen((open) => !open)}

                                    >


                                    <Palette size={17} />



                                    Appearance
                                    <ChevronDown
                                        size={15}
                                        className={appearanceOpen ? 'chevron-open' : ''}
                                    />


                                    </button>

                                    {appearanceOpen && ( <div className="appearance-options">
                                    <button
                                    type="button"
                                    className={`profile-menu-item ${theme === 'light' ? 'appearance-selected' : ''}`}
                                    onClick={() => {
                                    setTheme('light')
                                    setProfileOpen(false)
                                    setAppearanceOpen(false)
                                    }}
                                    > <Sun size={17} />
                                    Light </button>


                                        <button
                                            type="button"
                                            className={`profile-menu-item ${theme === 'dark' ? 'appearance-selected' : ''}`}
                                            onClick={() => {
                                                setTheme('dark')
                                                setProfileOpen(false)
                                                setAppearanceOpen(false)
                                            }}
                                        >
                                            <Moon size={17} />
                                            Dark
                                        </button>
                                    </div>


                                    )}


                                    <button
                                        type="button"
                                        className="profile-menu-item profile-logout"
                                        role="menuitem"
                                        onClick={handleLogout}
                                    >
                                        <LogOut size={17} />
                                        Log out
                                    </button>
                                </div>
                            )}
                        </div>
                    ) : (
                        <>
                            <Link to="/login" className="login-btn">
                                <UserRound
                                    className="login-icon"
                                    fill="black"
                                />
                                <span>Login</span>
                            </Link>
                            <Link to="/register" className="get-started-btn">
                                Get Started
                            </Link>
                        </>
                    )}
                </div>
            </div>
        </header>
    )
}

export default Navbar

