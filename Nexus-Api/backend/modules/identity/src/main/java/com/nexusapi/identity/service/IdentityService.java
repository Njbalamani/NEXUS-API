package com.nexusapi.identity.service;

import com.nexusapi.common.ApiException;
import com.nexusapi.common.AuthenticatedUser;
import com.nexusapi.common.Roles;
import com.nexusapi.common.enums.AccountStatus;
import com.nexusapi.common.enums.Role;
import com.nexusapi.identity.dto.*;
import com.nexusapi.persistence.entity.*;
import com.nexusapi.persistence.repository.*;
import com.nexusapi.platform.audit.AuditService;
import com.nexusapi.platform.config.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class IdentityService {
    private final OrganizationRepository organizations;
    private final UserRepository users;
    private final TeamRepository teams;
    private final TeamMemberRepository teamMembers;
    private final ProjectRepository projects;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public IdentityService(OrganizationRepository organizations, UserRepository users, TeamRepository teams,
                           TeamMemberRepository teamMembers, ProjectRepository projects, PasswordEncoder passwordEncoder,
                           AuditService auditService, CurrentUser currentUser) {
        this.organizations = organizations;
        this.users = users;
        this.teams = teams;
        this.teamMembers = teamMembers;
        this.projects = projects;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    public Organization createOrganization(String name, String domain, String plan) {
        Organization org = new Organization();
        org.setName(name);
        org.setSlug(uniqueSlug(name));
        org.setDomain(domain);
        org.setPlan(plan == null ? "STARTER" : plan.toUpperCase(Locale.ROOT));
        org.setStatus(AccountStatus.ACTIVE);
        Organization saved = organizations.save(org);
        auditService.log("ORGANIZATION_CREATED", "ORGANIZATION", saved.getId().toString(), name);
        return saved;
    }

    public Organization findOrganization(UUID id) {
        return organizations.findById(id).orElseThrow(() -> ApiException.notFound("Organization not found"));
    }

    public List<OrganizationResponse> listOrganizations() {
        AuthenticatedUser user = currentUser.required();
        List<Organization> orgs = user.hasRole(Roles.ADMIN)
                ? organizations.findAll()
                : List.of(findOrganization(user.organizationId()));
        return orgs.stream().map(this::toResponse).toList();
    }

    public OrganizationResponse updateOrganization(UUID id, OrganizationRequest request) {
        requireOrgAccess(id);
        Organization org = findOrganization(id);
        org.setName(request.name());
        org.setDomain(request.domain());
        if (request.plan() != null) org.setPlan(request.plan().toUpperCase(Locale.ROOT));
        organizations.save(org);
        auditService.log("ORGANIZATION_UPDATED", "ORGANIZATION", id.toString(), request.name());
        return toResponse(org);
    }

    public UserResponse createUser(UUID organizationId, CreateUserRequest request) {
        requireOrgAccess(organizationId);
        Organization org = findOrganization(organizationId);
        if (users.existsByEmailIgnoreCase(request.email())) throw ApiException.conflict("Email already registered");
        UserAccount user = new UserAccount();
        user.setOrganization(org);
        user.setEmail(request.email().toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRole(parseRole(request.role(), Role.DEVELOPER));
        user.setStatus(AccountStatus.ACTIVE);
        UserAccount saved = users.save(user);
        auditService.log("USER_CREATED", "USER", saved.getId().toString(), saved.getEmail());
        return toResponse(saved);
    }

    public List<UserResponse> listUsers(UUID organizationId) {
        requireOrgAccess(organizationId);
        return users.findByOrganizationId(organizationId).stream().map(this::toResponse).toList();
    }

    public UserResponse updateUser(UUID organizationId, UUID userId, UpdateUserRequest request) {
        requireOrgAccess(organizationId);
        UserAccount user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (!user.getOrganization().getId().equals(organizationId)) throw ApiException.notFound("User not found");
        if (request.fullName() != null) user.setFullName(request.fullName());
        if (request.role() != null) user.setRole(parseRole(request.role(), user.getRole()));
        if (request.status() != null) user.setStatus(parseStatus(request.status()));
        users.save(user);
        auditService.log("USER_UPDATED", "USER", userId.toString(), request.toString());
        return toResponse(user);
    }

    public TeamResponse createTeam(UUID organizationId, TeamRequest request) {
        requireOrgAccess(organizationId);
        Organization org = findOrganization(organizationId);
        Team team = new Team(org, request.name(), request.description());
        Team saved = teams.save(team);
        auditService.log("TEAM_CREATED", "TEAM", saved.getId().toString(), request.name());
        return toResponse(saved);
    }

    public List<TeamResponse> listTeams(UUID organizationId) {
        requireOrgAccess(organizationId);
        return teams.findByOrganizationId(organizationId).stream().map(this::toResponse).toList();
    }

    public void addTeamMember(UUID organizationId, UUID teamId, AddTeamMemberRequest request) {
        requireOrgAccess(organizationId);
        Team team = teams.findById(teamId).orElseThrow(() -> ApiException.notFound("Team not found"));
        if (!team.getOrganization().getId().equals(organizationId)) throw ApiException.notFound("Team not found");
        UserAccount user = users.findById(request.userId()).orElseThrow(() -> ApiException.notFound("User not found"));
        if (!user.getOrganization().getId().equals(organizationId)) throw ApiException.badRequest("User belongs to another organization");
        if (teamMembers.findByTeamIdAndUserId(teamId, request.userId()).isPresent()) throw ApiException.conflict("Already a team member");
        TeamMember member = new TeamMember();
        member.setTeam(team);
        member.setUser(user);
        member.setTeamRole(request.teamRole() == null ? "MEMBER" : request.teamRole().toUpperCase(Locale.ROOT));
        teamMembers.save(member);
        auditService.log("TEAM_MEMBER_ADDED", "TEAM", teamId.toString(), user.getEmail());
    }

    public List<UserResponse> listTeamMembers(UUID organizationId, UUID teamId) {
        requireOrgAccess(organizationId);
        return teamMembers.findByTeamId(teamId).stream().map(m -> toResponse(m.getUser())).toList();
    }

    public void removeTeamMember(UUID organizationId, UUID teamId, UUID userId) {
        requireOrgAccess(organizationId);
        TeamMember member = teamMembers.findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> ApiException.notFound("Team member not found"));
        teamMembers.delete(member);
        auditService.log("TEAM_MEMBER_REMOVED", "TEAM", teamId.toString(), userId.toString());
    }

    public ProjectResponse createProject(UUID organizationId, ProjectRequest request) {
        requireOrgAccess(organizationId);
        Organization org = findOrganization(organizationId);
        Team team = null;
        if (request.teamId() != null) {
            team = teams.findById(request.teamId()).orElseThrow(() -> ApiException.notFound("Team not found"));
            if (!team.getOrganization().getId().equals(organizationId)) throw ApiException.badRequest("Team belongs to another organization");
        }
        Project project = new Project();
        project.setOrganization(org);
        project.setTeam(team);
        project.setName(request.name());
        project.setDescription(request.description());
        project.setEnvironment(request.environment() == null ? "DEVELOPMENT" : request.environment().toUpperCase(Locale.ROOT));
        Project saved = projects.save(project);
        auditService.log("PROJECT_CREATED", "PROJECT", saved.getId().toString(), request.name());
        return toResponse(saved);
    }

    public List<ProjectResponse> listProjects(UUID organizationId) {
        requireOrgAccess(organizationId);
        return projects.findByOrganizationId(organizationId).stream().map(this::toResponse).toList();
    }

    public void deleteProject(UUID organizationId, UUID projectId) {
        requireOrgAccess(organizationId);
        Project project = projects.findById(projectId).orElseThrow(() -> ApiException.notFound("Project not found"));
        if (!project.getOrganization().getId().equals(organizationId)) throw ApiException.notFound("Project not found");
        projects.delete(project);
        auditService.log("PROJECT_DELETED", "PROJECT", projectId.toString(), project.getName());
    }

    public void requireOrgAccess(UUID organizationId) {
        AuthenticatedUser user = currentUser.required();
        if (!user.hasRole(Roles.ADMIN) && !user.organizationId().equals(organizationId)) {
            throw ApiException.forbidden("Organization access denied");
        }
    }

    private String uniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (base.isEmpty()) base = "org";
        String slug = base;
        int counter = 1;
        while (organizations.findBySlug(slug).isPresent()) slug = base + "-" + counter++;
        return slug;
    }

    private Role parseRole(String value, Role fallback) {
        if (value == null || value.isBlank()) return fallback;
        try { return Role.valueOf(value.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw ApiException.badRequest("Invalid role"); }
    }

    private AccountStatus parseStatus(String value) {
        try { return AccountStatus.valueOf(value.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw ApiException.badRequest("Invalid status"); }
    }

    private OrganizationResponse toResponse(Organization org) {
        return new OrganizationResponse(org.getId(), org.getName(), org.getSlug(), org.getDomain(), org.getPlan(),
                org.getStatus().name(), org.getCreatedAt());
    }

    private UserResponse toResponse(UserAccount user) {
        return new UserResponse(user.getId(), user.getOrganization().getId(), user.getEmail(), user.getFullName(),
                user.getRole().name(), user.getStatus().name(), user.getCreatedAt());
    }

    private TeamResponse toResponse(Team team) {
        return new TeamResponse(team.getId(), team.getOrganization().getId(), team.getName(), team.getDescription(), team.getCreatedAt());
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(project.getId(), project.getOrganization().getId(),
                project.getTeam() == null ? null : project.getTeam().getId(), project.getName(),
                project.getDescription(), project.getEnvironment(), project.getCreatedAt());
    }
}
