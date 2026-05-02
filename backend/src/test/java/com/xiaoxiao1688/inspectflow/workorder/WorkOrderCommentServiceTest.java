package com.xiaoxiao1688.inspectflow.workorder;

import com.xiaoxiao1688.inspectflow.auth.entity.RoleEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserAccountEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserRoleEntity;
import com.xiaoxiao1688.inspectflow.auth.mapper.RoleMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserAccountMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserRoleMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCommentCreateRequest;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderCommentEntity;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderCommentMapper;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import com.xiaoxiao1688.inspectflow.workorder.service.WorkOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class WorkOrderCommentServiceTest {

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private WorkOrderMapper workOrderMapper;

    @Autowired
    private WorkOrderCommentMapper workOrderCommentMapper;

    @Autowired
    private UserAccountMapper userAccountMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    private Long tenantId = 1L;
    private Long projectId = 1L;

    private UserAccountEntity adminUser;
    private UserAccountEntity maintainerUser;
    private UserAccountEntity regularUser;
    private UserAccountEntity anotherUser;

    private WorkOrderEntity adminWorkOrder;
    private WorkOrderEntity maintainerWorkOrder;
    private WorkOrderEntity regularUserWorkOrder;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        RoleEntity adminRole = createRole("TENANT_ADMIN", "租户管理员");
        RoleEntity maintainerRole = createRole("MAINTAINER", "维修人员");
        RoleEntity userRole = createRole("USER", "普通用户");

        adminUser = createUser("admin", "系统管理员");
        maintainerUser = createUser("maintainer", "维修人员小王");
        regularUser = createUser("user", "普通用户小李");
        anotherUser = createUser("another", "其他用户");

        assignRole(adminUser.getId(), adminRole.getId());
        assignRole(maintainerUser.getId(), maintainerRole.getId());
        assignRole(regularUser.getId(), userRole.getId());
        assignRole(anotherUser.getId(), userRole.getId());

        adminWorkOrder = createWorkOrder(adminUser.getId(), null, "PENDING_ASSIGN");
        maintainerWorkOrder = createWorkOrder(adminUser.getId(), maintainerUser.getId(), "PENDING_PROCESS");
        regularUserWorkOrder = createWorkOrder(regularUser.getId(), null, "PENDING_ASSIGN");
    }

    private RoleEntity createRole(String code, String name) {
        RoleEntity role = new RoleEntity();
        role.setTenantId(tenantId);
        role.setRoleCode(code);
        role.setRoleName(name);
        role.setDeleted(0);
        roleMapper.insert(role);
        return role;
    }

    private UserAccountEntity createUser(String username, String nickname) {
        UserAccountEntity user = new UserAccountEntity();
        user.setTenantId(tenantId);
        user.setUsername(username);
        user.setPasswordHash("test");
        user.setNickname(nickname);
        user.setStatus("ENABLED");
        user.setDeleted(0);
        userAccountMapper.insert(user);
        return user;
    }

    private void assignRole(Long userId, Long roleId) {
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setTenantId(tenantId);
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRoleMapper.insert(userRole);
    }

    private WorkOrderEntity createWorkOrder(Long reporterId, Long assigneeId, String status) {
        WorkOrderEntity workOrder = new WorkOrderEntity();
        workOrder.setTenantId(tenantId);
        workOrder.setProjectId(projectId);
        workOrder.setOrderNo("WO" + System.currentTimeMillis());
        workOrder.setTitle("测试工单");
        workOrder.setDescription("测试描述");
        workOrder.setPriority("MEDIUM");
        workOrder.setStatus(status);
        workOrder.setReporterUserId(reporterId);
        workOrder.setAssigneeUserId(assigneeId);
        workOrder.setDeleted(0);
        workOrderMapper.insert(workOrder);
        return workOrder;
    }

    private WorkOrderCommentEntity createComment(Long workOrderId, Long commenterId, String content) {
        WorkOrderCommentEntity comment = new WorkOrderCommentEntity();
        comment.setTenantId(tenantId);
        comment.setWorkOrderId(workOrderId);
        comment.setCommenterUserId(commenterId);
        comment.setContent(content);
        workOrderCommentMapper.insert(comment);
        return comment;
    }

    private void setCurrentUser(UserAccountEntity user, List<String> roles) {
        AuthUser authUser = new AuthUser(
                user.getId(),
                user.getTenantId(),
                user.getUsername(),
                user.getNickname(),
                roles
        );
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        authUser,
                        null,
                        roles.stream()
                                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                                .collect(Collectors.toList())
                );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    @DisplayName("管理员可以创建评论")
    void adminCanCreateComment() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        var request = new WorkOrderCommentCreateRequest("这是管理员的评论");
        var response = workOrderService.createComment(regularUserWorkOrder.getId(), request);

        assertNotNull(response);
        assertNotNull(response.id());
        assertEquals("这是管理员的评论", response.content());
        assertEquals(adminUser.getId(), response.commenterUserId());
    }

    @Test
    @DisplayName("维修人员可以对分配给自己的工单创建评论")
    void maintainerCanCreateCommentOnAssignedWorkOrder() {
        setCurrentUser(maintainerUser, List.of("MAINTAINER"));

        var request = new WorkOrderCommentCreateRequest("维修人员的评论");
        var response = workOrderService.createComment(maintainerWorkOrder.getId(), request);

        assertNotNull(response);
        assertEquals("维修人员的评论", response.content());
        assertEquals(maintainerUser.getId(), response.commenterUserId());
    }

    @Test
    @DisplayName("普通用户可以对自己报告的工单创建评论")
    void regularUserCanCreateCommentOnOwnWorkOrder() {
        setCurrentUser(regularUser, List.of("USER"));

        var request = new WorkOrderCommentCreateRequest("报修人的评论");
        var response = workOrderService.createComment(regularUserWorkOrder.getId(), request);

        assertNotNull(response);
        assertEquals("报修人的评论", response.content());
        assertEquals(regularUser.getId(), response.commenterUserId());
    }

    @Test
    @DisplayName("越权创建评论返回 work order not found")
    void unauthorizedCreateCommentReturnsNotFound() {
        setCurrentUser(anotherUser, List.of("USER"));

        var request = new WorkOrderCommentCreateRequest("越权评论");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.createComment(regularUserWorkOrder.getId(), request));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("管理员可以查看任意工单的评论")
    void adminCanViewAnyWorkOrderComments() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));
        createComment(regularUserWorkOrder.getId(), adminUser.getId(), "评论1");
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "评论2");

        var comments = workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10);
        assertNotNull(comments);
        assertEquals(2, comments.getRecords().size());
    }

    @Test
    @DisplayName("维修人员只能查看分配给自己的工单的评论")
    void maintainerCanOnlyViewAssignedWorkOrderComments() {
        setCurrentUser(maintainerUser, List.of("MAINTAINER"));
        createComment(maintainerWorkOrder.getId(), adminUser.getId(), "评论1");

        var comments = workOrderService.listComments(maintainerWorkOrder.getId(), 1, 10);
        assertNotNull(comments);
        assertEquals(1, comments.getRecords().size());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("普通用户只能查看自己报告的工单的评论")
    void regularUserCanOnlyViewOwnWorkOrderComments() {
        setCurrentUser(regularUser, List.of("USER"));
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "我的评论");

        var comments = workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10);
        assertNotNull(comments);
        assertEquals(1, comments.getRecords().size());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(maintainerWorkOrder.getId(), 1, 10));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("越权查看评论返回 work order not found")
    void unauthorizedViewReturnsNotFound() {
        setCurrentUser(anotherUser, List.of("USER"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("page < 1 时抛出异常")
    void pageLessThanOneThrowsException() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        BusinessException ex1 = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(maintainerWorkOrder.getId(), 0, 10));
        assertEquals(4001, ex1.getCode());
        assertEquals("page must be >= 1", ex1.getMessage());

        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(maintainerWorkOrder.getId(), -5, 10));
        assertEquals(4001, ex2.getCode());
    }

    @Test
    @DisplayName("size 超出范围时抛出异常")
    void sizeOutOfRangeThrowsException() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        BusinessException ex1 = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(maintainerWorkOrder.getId(), 1, 0));
        assertEquals(4002, ex1.getCode());
        assertEquals("size must be between 1 and 100", ex1.getMessage());

        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> workOrderService.listComments(maintainerWorkOrder.getId(), 1, 101));
        assertEquals(4002, ex2.getCode());
    }

    @Test
    @DisplayName("评论按创建时间升序排列")
    void commentsOrderedByCreatedAtAsc() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        createComment(regularUserWorkOrder.getId(), adminUser.getId(), "评论1");
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "评论2");
        createComment(regularUserWorkOrder.getId(), maintainerUser.getId(), "评论3");

        var comments = workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10);
        assertNotNull(comments);
        assertEquals(3, comments.getRecords().size());

        for (int i = 1; i < comments.getRecords().size(); i++) {
            var prev = comments.getRecords().get(i - 1);
            var curr = comments.getRecords().get(i);
            assertTrue(prev.createdAt().isBefore(curr.createdAt()) || prev.createdAt().isEqual(curr.createdAt()));
        }
    }

    @Test
    @DisplayName("评论返回包含评论人昵称")
    void commentResponseContainsCommenterNickname() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "用户评论");

        var comments = workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10);
        assertNotNull(comments);
        assertEquals(1, comments.getRecords().size());

        var comment = comments.getRecords().get(0);
        assertEquals(regularUser.getId(), comment.commenterUserId());
        assertEquals(regularUser.getNickname(), comment.commenterNickname());
    }

    @Test
    @DisplayName("评论人不存在时，commenterNickname 为 null")
    void commenterNotFoundReturnsNullNickname() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        long nonExistentUserId = 999999L;
        WorkOrderCommentEntity commentWithMissingCommenter = new WorkOrderCommentEntity();
        commentWithMissingCommenter.setTenantId(tenantId);
        commentWithMissingCommenter.setWorkOrderId(regularUserWorkOrder.getId());
        commentWithMissingCommenter.setCommenterUserId(nonExistentUserId);
        commentWithMissingCommenter.setContent("测试评论");
        workOrderCommentMapper.insert(commentWithMissingCommenter);

        var comments = workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10);
        var targetComment = comments.getRecords().stream()
                .filter(c -> c.commenterUserId() != null && c.commenterUserId().equals(nonExistentUserId))
                .findFirst();

        assertTrue(targetComment.isPresent());
        assertNull(targetComment.get().commenterNickname());
    }

    @Test
    @DisplayName("评论人昵称空白时，commenterNickname 为 null")
    void commenterNicknameBlankReturnsNull() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        UserAccountEntity userWithBlankNickname = new UserAccountEntity();
        userWithBlankNickname.setTenantId(tenantId);
        userWithBlankNickname.setUsername("blanknick");
        userWithBlankNickname.setPasswordHash("test");
        userWithBlankNickname.setNickname("   ");
        userWithBlankNickname.setStatus("ENABLED");
        userWithBlankNickname.setDeleted(0);
        userAccountMapper.insert(userWithBlankNickname);

        WorkOrderCommentEntity commentWithBlankNickname = new WorkOrderCommentEntity();
        commentWithBlankNickname.setTenantId(tenantId);
        commentWithBlankNickname.setWorkOrderId(regularUserWorkOrder.getId());
        commentWithBlankNickname.setCommenterUserId(userWithBlankNickname.getId());
        commentWithBlankNickname.setContent("测试评论");
        workOrderCommentMapper.insert(commentWithBlankNickname);

        var comments = workOrderService.listComments(regularUserWorkOrder.getId(), 1, 10);
        var targetComment = comments.getRecords().stream()
                .filter(c -> c.commenterUserId() != null && c.commenterUserId().equals(userWithBlankNickname.getId()))
                .findFirst();

        assertTrue(targetComment.isPresent());
        assertNull(targetComment.get().commenterNickname());
    }
}
