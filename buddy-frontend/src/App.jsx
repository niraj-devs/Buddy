import GoalManagement from './components/GoalManagement'
import AcademicManagement from './components/AcademicManagement'
import RevisionManagement from './components/RevisionManagement'
import Opportunities from './components/Opportunities'
import Projects from './components/Projects'

import {
    BrowserRouter, Routes, Route, useLocation, Navigate,
} from 'react-router-dom'

import Navbar from './components/Navbar'
import WorkspaceLayout from './components/WorkspaceLayout'
import AdminLayout from './components/AdminLayout'
import AdminDashboard from './components/AdminDashboard'
import AdminModulePlaceholder from './components/AdminModulePlaceholder'
import Mpage from './components/Mpage'
import Explore from './components/Explore'
import Features from './components/Features'
import HowItWorks from './components/HowItWorks'
import CTA from './components/CTA'
import Footer from './components/Footer'
import ScrollToSection from './components/ScrollToSection'
import Login from './pages/auth/Login'
import Register from './pages/auth/Register'
import ProtectedRoute from './components/auth/ProtectedRoute'
import AdminProtectedRoute from './components/auth/AdminProtectedRoute'
import AdminAcademicManagement from './components/AdminAcademicManagement'
import AdminOpportunityManagement from './components/AdminOpportunityManagement'
import AdminRoadmapManagement from './components/AdminRoadmapManagement'
import AdminSkillManagement from './components/AdminSkillManagement'
import AdminEvidenceReview from './components/AdminEvidenceReview'
import Dashboard from './components/Dashboard'
import SkillsManagement from './components/SkillsManagement'
import CareerRoadmaps from './components/CareerRoadmaps'
import StudentProfile from './pages/student/StudentProfile'
import Settings from './pages/settings/Settings'

function AppContent() {
    const location = useLocation()

    const isAuthPage =
        location.pathname === '/login' ||
        location.pathname === '/register'

    const isAdminRoute = location.pathname.startsWith('/admin')

    const showPublicShell = !isAuthPage && !isAdminRoute

    return (
        <>
            <ScrollToSection />

            <div className={showPublicShell ? 'app-with-navbar' : ''}>
                {showPublicShell && <Navbar />}

                <Routes>
                    <Route
                        path="/"
                        element={
                            <>
                                <Mpage />
                                <Features />
                                <HowItWorks />
                                <CTA />
                            </>
                        }
                    />

                    <Route element={<AdminProtectedRoute />}>
                        <Route element={<AdminLayout />}>
                            <Route
                                path="/admin"
                                element={<Navigate to="/admin/dashboard" replace />}
                            />
                            <Route
                                path="/admin/dashboard"
                                element={<AdminDashboard />}
                            />
                            <Route
                                path="/admin/academics"
                                element={<AdminAcademicManagement />}
                            />                            <Route
                                path="/admin/roadmaps"
                                element={<AdminRoadmapManagement />}
                            />
                            <Route
                                path="/admin/skills"
                                element={<AdminSkillManagement />}
                            />
                            <Route
                                path="/admin/evidence"
                                element={<AdminEvidenceReview />}
                            />
                            <Route
                                path="/admin/opportunities"
                                element={<AdminOpportunityManagement />}
                            />
                            <Route
                                path="/admin/students"
                                element={<AdminModulePlaceholder title="Student Management" description="View and manage registered students and their platform access." />}
                            />
                            <Route
                                path="/admin/projects"
                                element={<AdminModulePlaceholder title="Project Management" description="Review and manage student projects and platform project resources." />}
                            />
                            <Route
                                path="/admin/reports"
                                element={<AdminModulePlaceholder title="Reports and Analytics" description="Review platform activity and administrative reports." />}
                            />
                            <Route
                                path="/admin/settings"
                                element={<AdminModulePlaceholder title="Administration Settings" description="Manage administrative preferences and platform configuration." />}
                            />
                        </Route>
                    </Route>

                    <Route element={<ProtectedRoute />}>
                        <Route element={<WorkspaceLayout />}>
                            <Route path="/explore" element={<Explore />} />
                            <Route path="/dashboard" element={<Dashboard />} />
                            <Route path="/skills" element={<SkillsManagement />} />
                            <Route path="/roadmaps" element={<CareerRoadmaps />} />
                            <Route path="/academics" element={<AcademicManagement />} />
                            <Route path="/goals" element={<GoalManagement />} />
                            <Route path="/revisions" element={<RevisionManagement />} />
                            <Route path="/opportunities" element={<Opportunities />} />
                            <Route path="/projects" element={<Projects />} />
                            <Route path="/settings" element={<StudentProfile />} />
                            <Route path="/settings/preferences" element={<Settings />} />
                        </Route>
                    </Route>

                    <Route path="/login" element={<Login />} />
                    <Route path="/register" element={<Register />} />
                </Routes>

                {showPublicShell && <Footer />}
            </div>
        </>
    )
}

function App() {
    return (
        <BrowserRouter>
            <AppContent />
        </BrowserRouter>
    )
}

export default App