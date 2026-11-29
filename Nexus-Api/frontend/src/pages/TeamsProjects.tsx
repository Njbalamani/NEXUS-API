import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Boxes, Plus, UserPlus, Users } from 'lucide-react';
import { api } from '../api/client';
import type { Organization, Project, Team, User } from '../api/types';
import { EmptyState, ErrorBanner, Loading, Panel } from '../components/Layout';
import { useAuth } from '../context/AuthContext';
import { formatDate } from '../utils/format';

export function TeamsProjects() {
  const { user } = useAuth();
  const orgId = user?.organizationId;
  const [organization, setOrganization] = useState<Organization | null>(null);
  const [teams, setTeams] = useState<Team[]>([]);
  const [projects, setProjects] = useState<Project[]>([]);
  const [users, setUsers] = useState<User[]>([]);
  const [teamForm, setTeamForm] = useState({ name: '', description: '' });
  const [projectForm, setProjectForm] = useState({ name: '', description: '', environment: 'DEVELOPMENT', teamId: '' });
  const [memberForm, setMemberForm] = useState({ email: '', password: '', fullName: '', role: 'DEVELOPER', teamId: '', teamRole: 'MEMBER' });
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    if (!orgId) return;
    const [orgData, teamData, projectData, userData] = await Promise.all([
      api<Organization>(`/api/v1/organizations/${orgId}`),
      api<Team[]>(`/api/v1/organizations/${orgId}/teams`),
      api<Project[]>(`/api/v1/organizations/${orgId}/projects`),
      api<User[]>(`/api/v1/organizations/${orgId}/users`),
    ]);
    setOrganization(orgData);
    setTeams(teamData);
    setProjects(projectData);
    setUsers(userData);
  }, [orgId]);

  useEffect(() => {
    let active = true;
    load().catch(err => { if (active) setError(err instanceof Error ? err.message : 'Unable to load workspace'); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [load]);

  function notifyError(err: unknown) { setError(err instanceof Error ? err.message : 'Operation failed'); setSuccess(null); }

  async function createTeam(event: FormEvent) {
    event.preventDefault();
    if (!orgId) return;
    try {
      await api(`/api/v1/organizations/${orgId}/teams`, { method: 'POST', body: JSON.stringify(teamForm) });
      setTeamForm({ name: '', description: '' });
      setSuccess('Team created.');
      await load();
    } catch (err) { notifyError(err); }
  }

  async function createProject(event: FormEvent) {
    event.preventDefault();
    if (!orgId) return;
    try {
      await api(`/api/v1/organizations/${orgId}/projects`, { method: 'POST', body: JSON.stringify({ ...projectForm, teamId: projectForm.teamId || null }) });
      setProjectForm({ name: '', description: '', environment: 'DEVELOPMENT', teamId: '' });
      setSuccess('Project created.');
      await load();
    } catch (err) { notifyError(err); }
  }

  async function addMember(event: FormEvent) {
    event.preventDefault();
    if (!orgId) return;
    try {
      const created = await api<User>(`/api/v1/organizations/${orgId}/users`, {
        method: 'POST',
        body: JSON.stringify({ email: memberForm.email, password: memberForm.password, fullName: memberForm.fullName, role: memberForm.role }),
      });
      if (memberForm.teamId) {
        await api(`/api/v1/organizations/${orgId}/teams/${memberForm.teamId}/members`, {
          method: 'POST',
          body: JSON.stringify({ userId: created.id, teamRole: memberForm.teamRole }),
        });
      }
      setMemberForm({ email: '', password: '', fullName: '', role: 'DEVELOPER', teamId: '', teamRole: 'MEMBER' });
      setSuccess('Member added to the organization.');
      await load();
    } catch (err) { notifyError(err); }
  }

  if (loading) return <Loading />;

  return (
    <div className="page-stack">
      <div className="page-heading"><div><div className="eyebrow">WORKSPACE</div><h2>Teams & Projects</h2><p className="muted">{organization?.name ?? 'Your organization'} · collaborate with clear ownership.</p></div><div className="heading-glyph"><Users size={28} /></div></div>
      {error && <ErrorBanner message={error} />}
      {success && <div className="success-banner">{success}</div>}
      <div className="three-column">
        <Panel title="Teams" subtitle={`${teams.length} teams`}>
          <form className="form-stack" onSubmit={createTeam}><label>Name<input value={teamForm.name} onChange={e => setTeamForm({ ...teamForm, name: e.target.value })} required /></label><label>Description<input value={teamForm.description} onChange={e => setTeamForm({ ...teamForm, description: e.target.value })} /></label><button className="secondary-button" type="submit"><Plus size={15} /> Add team</button></form>
          <div className="list-divider" />
          {teams.length === 0 ? <EmptyState title="No teams" message="Create a team to group developers." /> : <div className="kv-list">{teams.map(team => <div key={team.id}><span>{team.name}</span><strong className="small">{formatDate(team.createdAt)}</strong></div>)}</div>}
        </Panel>
        <Panel title="Projects" subtitle={`${projects.length} projects`}>
          <form className="form-stack" onSubmit={createProject}>
            <label>Name<input value={projectForm.name} onChange={e => setProjectForm({ ...projectForm, name: e.target.value })} required /></label>
            <label>Team<select value={projectForm.teamId} onChange={e => setProjectForm({ ...projectForm, teamId: e.target.value })}><option value="">No team</option>{teams.map(team => <option key={team.id} value={team.id}>{team.name}</option>)}</select></label>
            <label>Environment<select value={projectForm.environment} onChange={e => setProjectForm({ ...projectForm, environment: e.target.value })}><option>DEVELOPMENT</option><option>STAGING</option><option>PRODUCTION</option></select></label>
            <label>Description<input value={projectForm.description} onChange={e => setProjectForm({ ...projectForm, description: e.target.value })} /></label>
            <button className="secondary-button" type="submit"><Boxes size={15} /> Add project</button>
          </form>
          <div className="list-divider" />
          {projects.length === 0 ? <EmptyState title="No projects" message="Projects help separate environments and integrations." /> : <div className="kv-list">{projects.map(project => <div key={project.id}><span>{project.name}</span><strong className="small">{project.environment}</strong></div>)}</div>}
        </Panel>
        <Panel title="Members" subtitle={`${users.length} users`}>
          <form className="form-stack" onSubmit={addMember}>
            <label>Full name<input value={memberForm.fullName} onChange={e => setMemberForm({ ...memberForm, fullName: e.target.value })} required /></label>
            <label>Email<input type="email" value={memberForm.email} onChange={e => setMemberForm({ ...memberForm, email: e.target.value })} required /></label>
            <label>Temporary password<input type="password" value={memberForm.password} onChange={e => setMemberForm({ ...memberForm, password: e.target.value })} required minLength={8} /></label>
            <div className="form-grid"><label>Role<select value={memberForm.role} onChange={e => setMemberForm({ ...memberForm, role: e.target.value })}><option>DEVELOPER</option><option>OWNER</option><option>USER</option><option>ADMIN</option></select></label><label>Team<select value={memberForm.teamId} onChange={e => setMemberForm({ ...memberForm, teamId: e.target.value })}><option value="">None</option>{teams.map(team => <option key={team.id} value={team.id}>{team.name}</option>)}</select></label></div>
            <button className="secondary-button" type="submit"><UserPlus size={15} /> Add member</button>
          </form>
          <div className="list-divider" />
          {users.length === 0 ? <EmptyState title="No members" message="Invite teammates to collaborate." /> : <div className="kv-list">{users.map(member => <div key={member.id}><span>{member.fullName}</span><strong className="small">{member.role}</strong></div>)}</div>}
        </Panel>
      </div>
    </div>
  );
}
