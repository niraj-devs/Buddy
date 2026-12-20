import { Outlet } from 'react-router-dom'
import './WorkspaceLayout.css'

function WorkspaceLayout() {
    return (
        <div className="buddy-workspace-shell">
            <main className="buddy-workspace-content">
                <Outlet />
            </main>
        </div>
    )
}

export default WorkspaceLayout
