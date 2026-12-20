import { useEffect, useRef, useState } from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import {
    LayoutDashboard, BookOpen, Map, RefreshCw,
    BriefcaseBusiness, FolderKanban, Compass, Settings, ChevronDown,
} from 'lucide-react'
import './WorkspaceMenu.css'

const primaryItems = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { to: '/academics', label: 'Academics', icon: BookOpen },
    { to: '/roadmaps', label: 'Roadmaps', icon: Map },
    { to: '/revisions', label: 'Revisions', icon: RefreshCw },
    { to: '/opportunities', label: 'Opportunities', icon: BriefcaseBusiness },
    { to: '/projects', label: 'Projects', icon: FolderKanban },
]

const moreItems = [
    { to: '/explore', label: 'Explore', icon: Compass },
    { to: '/settings/preferences', label: 'Settings', icon: Settings },
]

function WorkspaceMenu() {
    const { pathname } = useLocation()
    const [open, setOpen] = useState(false)
    const [moreOpen, setMoreOpen] = useState(false)
    const menuRef = useRef(null)
    const [indicatorStyle, setIndicatorStyle] = useState({ opacity: 0 })

    const closeMenu = () => {
        setOpen(false)
        setMoreOpen(false)
        window.dispatchEvent(new Event('buddy-workspace-menu-closed'))
    }

    useEffect(() => {
        const handleMenuEvent = (event) => setOpen(Boolean(event.detail?.open))
        const handleMenuClosed = () => {
            setOpen(false)
            setMoreOpen(false)
        }

        window.addEventListener('buddy-workspace-menu', handleMenuEvent)
        window.addEventListener('buddy-workspace-menu-closed', handleMenuClosed)

        return () => {
            window.removeEventListener('buddy-workspace-menu', handleMenuEvent)
            window.removeEventListener('buddy-workspace-menu-closed', handleMenuClosed)
        }
    }, [])

    useEffect(() => {
        setOpen(false)
        setMoreOpen(false)
        window.dispatchEvent(new Event('buddy-workspace-menu-closed'))
    }, [pathname])

    useEffect(() => {
        if (!open) return
        const menu = menuRef.current
        if (!menu) return

        let timeoutId
        const dismissMenu = () => {
            setOpen(false)
            window.dispatchEvent(new Event('buddy-workspace-menu-closed'))
        }
        const resetTimer = () => {
            window.clearTimeout(timeoutId)
            timeoutId = window.setTimeout(dismissMenu, 6000)
        }

        resetTimer()
        menu.addEventListener('pointerdown', resetTimer)
        menu.addEventListener('keydown', resetTimer)
        menu.addEventListener('touchstart', resetTimer)
        menu.addEventListener('wheel', resetTimer)

        return () => {
            window.clearTimeout(timeoutId)
            menu.removeEventListener('pointerdown', resetTimer)
            menu.removeEventListener('keydown', resetTimer)
            menu.removeEventListener('touchstart', resetTimer)
            menu.removeEventListener('wheel', resetTimer)
        }
    }, [open])

    useEffect(() => {
        if (!moreOpen && !open) return

        const handleEscape = (event) => {
            if (event.key === 'Escape') closeMenu()
        }
        const handleOutsideClick = (event) => {
            if (
                menuRef.current &&
                !menuRef.current.contains(event.target) &&
                !event.target.closest('.workspace-navbar-menu-trigger')
            ) {
                closeMenu()
            }
        }

        document.addEventListener('keydown', handleEscape)
        document.addEventListener('mousedown', handleOutsideClick)

        return () => {
            document.removeEventListener('keydown', handleEscape)
            document.removeEventListener('mousedown', handleOutsideClick)
        }
    }, [open, moreOpen])


    // Move the shared liquid indicator to the active primary link.
    useEffect(() => {
        const nav = menuRef.current
        if (!nav) return

        const updateIndicator = () => {
            const activeLink = nav.querySelector(':scope > .workspace-bottom-link.is-active')
            if (!activeLink) {
                setIndicatorStyle(previous => ({ ...previous, opacity: 0 }))
                return
            }

            const navRect = nav.getBoundingClientRect()
            const linkRect = activeLink.getBoundingClientRect()

            setIndicatorStyle({
                left: linkRect.left - navRect.left,
                top: linkRect.top - navRect.top,
                width: linkRect.width,
                height: linkRect.height,
                opacity: 1,
            })
        }

        const frame = requestAnimationFrame(updateIndicator)
        window.addEventListener('resize', updateIndicator)

        return () => {
            cancelAnimationFrame(frame)
            window.removeEventListener('resize', updateIndicator)
        }
    }, [pathname, open])
    const renderLink = ({ to, label, icon: Icon }) => (
        <NavLink
            key={to}
            to={to}
            end
            className={({ isActive }) =>
                `workspace-bottom-link ${isActive ? 'is-active' : ''}`
            }
            aria-label={label}
            title={label}
            onClick={closeMenu}
        >
            <Icon size={19} strokeWidth={2} aria-hidden="true" />
            <span>{label}</span>
        </NavLink>
    )

    return (
        <>
            {open && (
                <button
                    type="button"
                    className="workspace-menu-backdrop"
                    aria-label="Close workspace menu"
                    onClick={closeMenu}
                />
            )}

            <nav
                ref={menuRef}
                className={`workspace-bottom-nav ${open ? 'is-open' : ''}`}
                aria-label="Workspace navigation"
            >
                <span
                    className="workspace-liquid-indicator"
                    style={indicatorStyle}
                    aria-hidden="true"
                />
                {primaryItems.map(renderLink)}

                <div className="workspace-more-wrapper">
                    <button
                        type="button"
                        className="workspace-bottom-link workspace-more-trigger"
                        aria-expanded={moreOpen}
                        aria-haspopup="true"
                        onClick={() => setMoreOpen(value => !value)}
                    >
                        <span>More</span>
                        <ChevronDown
                            size={16}
                            className={moreOpen ? 'workspace-more-chevron-open' : ''}
                        />
                    </button>
                    <div className={`workspace-more-dropdown ${moreOpen ? 'is-open' : ''}`}>
                        {moreItems.map(renderLink)}
                    </div>
                </div>

                <div className="workspace-compact-extra-links">
                    {moreItems.map(renderLink)}
                </div>
            </nav>
        </>
    )
}

export default WorkspaceMenu
