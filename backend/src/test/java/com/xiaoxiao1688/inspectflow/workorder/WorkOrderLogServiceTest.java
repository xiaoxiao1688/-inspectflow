package com.xiaoxiao1688.inspectflow.workorder;

import com.xiaoxiao1688.inspectflow.auth.entity.RoleEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserAccountEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserRoleEntity;
import com.xiaoxiao1688.inspectflow.auth.mapper.RoleMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserAccountMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserRoleMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderActionRequest;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderLogEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderLogMapper;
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
class WorkOrderLogServiceTest {

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private WorkOrderMapper workOrderMapper;

    @Autowired
    private WorkOrderLogMapper workOrderLogMapper;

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

        createWorkOrderLog(adminWorkOrder.getId(), adminUser.getId(), "CREATE", null, "PENDING_ASSIGN");
        createWorkOrderLog(maintainerWorkOrder.getId(), adminUser.getId(), "CREATE", null, "PENDING_ASSIGN");
        createWorkOrderLog(maintainerWorkOrder.getId(), adminUser.getId(), "ASSIGN", "PENDING_ASSIGN", "PENDING_PROCESS");
        createWorkOrderLog(regularUserWorkOrder.getId(), regularUser.getId(), "CREATE", null, "PENDING_ASSIGN");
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

    private void createWorkOrderLog(Long workOrderId, Long operatorId, String actionType, String fromStatus, String toStatus) {
        WorkOrderLogEntity log = new WorkOrderLogEntity();
        log.setTenantId(tenantId);
        log.setWorkOrderId(workOrderId);
        log.setActionType(actionType);
        log.setOperatorUserId(operatorId);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setRemark("测试操作");
        workOrderLogMapper.insert(log);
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
    @DisplayName("管理员可以查看任意工单的日志")
    void adminCanViewAnyWorkOrderLogs() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        var logs1 = workOrderService.listLogs(adminWorkOrder.getId(), 1, 10);
        assertNotNull(logs1);
        assertTrue(logs1.getRecords().size() > 0);

        var logs2 = workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 10);
        assertNotNull(logs2);
        assertTrue(logs2.getRecords().size() > 0);

        var logs3 = workOrderService.listLogs(regularUserWorkOrder.getId(), 1, 10);
        assertNotNull(logs3);
        assertTrue(logs3.getRecords().size() > 0);
    }

    @Test
    @DisplayName("维修人员只能查看分配给自己的工单的日志")
    void maintainerCanOnlyViewAssignedWorkOrderLogs() {
        setCurrentUser(maintainerUser, List.of("MAINTAINER"));

        var logs = workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 10);
        assertNotNull(logs);
        assertTrue(logs.getRecords().size() > 0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(regularUserWorkOrder.getId(), 1, 10));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("普通用户只能查看自己报告的工单的日志")
    void regularUserCanOnlyViewOwnWorkOrderLogs() {
        setCurrentUser(regularUser, List.of("USER"));

        var logs = workOrderService.listLogs(regularUserWorkOrder.getId(), 1, 10);
        assertNotNull(logs);
        assertTrue(logs.getRecords().size() > 0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 10));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("越权访问其他用户工单日志返回 not found（不泄露信息）")
    void unauthorizedAccessReturnsNotFound() {
        setCurrentUser(anotherUser, List.of("USER"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(regularUserWorkOrder.getId(), 1, 10));
        assertEquals("work order not found", ex.getMessage());
    }

    @Test
    @DisplayName("page < 1 时抛出异常")
    void pageLessThanOneThrowsException() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        BusinessException ex1 = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(maintainerWorkOrder.getId(), 0, 10));
        assertEquals(4001, ex1.getCode());
        assertEquals("page must be >= 1", ex1.getMessage());

        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(maintainerWorkOrder.getId(), -5, 10));
        assertEquals(4001, ex2.getCode());
        assertEquals("page must be >= 1", ex2.getMessage());
    }

    @Test
    @DisplayName("size 超出范围时抛出异常")
    void sizeOutOfRangeThrowsException() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        BusinessException ex1 = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 0));
        assertEquals(4002, ex1.getCode());
        assertEquals("size must be between 1 and 100", ex1.getMessage());

        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 101));
        assertEquals(4002, ex2.getCode());
        assertEquals("size must be between 1 and 100", ex2.getMessage());

        BusinessException ex3 = assertThrows(BusinessException.class,
                () -> workOrderService.listLogs(maintainerWorkOrder.getId(), 1, -10));
        assertEquals(4002, ex3.getCode());
        assertEquals("size must be between 1 and 100", ex3.getMessage());
    }

    @Test
    @DisplayName("合法分页参数正常执行")
    void validParamsWorkCorrectly() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        var logs = workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 50);
        assertNotNull(logs);
        assertEquals(1, logs.getCurrent());
        assertEquals(50, logs.getSize());
    }

    @Test
    @DisplayName("日志按时间升序排列")
    void logsOrderedByTimeAsc() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        var logs = workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 10);
        assertNotNull(logs);
        assertTrue(logs.getRecords().size() >= 2);

        for (int i = 1; i < logs.getRecords().size(); i++) {
            var prev = logs.getRecords().get(i - 1);
            var curr = logs.getRecords().get(i);
            assertTrue(prev.createdAt().isBefore(curr.createdAt()) || prev.createdAt().isEqual(curr.createdAt()));
        }
    }

    @Test
    @DisplayName("日志返回包含操作人昵称")
    void logResponseContainsOperatorNickname() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        var logs = workOrderService.listLogs(maintainerWorkOrder.getId(), 1, 10);
        assertNotNull(logs);
        assertTrue(logs.getRecords().size() > 0);

        var log = logs.getRecords().get(0);
        assertEquals(adminUser.getId(), log.operatorUserId());
        assertEquals(adminUser.getNickname(), log.operatorNickname());
    }

    @Test
    @DisplayName("操作人不存在时，operatorNickname 为 null")
    void operatorNotFoundReturnsNullNickname() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        long nonExistentUserId = 999999L;
        WorkOrderLogEntity logWithMissingOperator = new WorkOrderLogEntity();
        logWithMissingOperator.setTenantId(tenantId);
        logWithMissingOperator.setWorkOrderId(adminWorkOrder.getId());
        logWithMissingOperator.setActionType("TEST");
        logWithMissingOperator.setOperatorUserId(nonExistentUserId);
        logWithMissingOperator.setFromStatus("PENDING_ASSIGN");
        logWithMissingOperator.setToStatus("PENDING_PROCESS");
        logWithMissingOperator.setRemark("test");
        workOrderLogMapper.insert(logWithMissingOperator);

        var logs = workOrderService.listLogs(adminWorkOrder.getId(), 1, 10);
        var targetLog = logs.getRecords().stream()
                .filter(l -> l.operatorUserId() != null && l.operatorUserId().equals(nonExistentUserId))
                .findFirst();

        assertTrue(targetLog.isPresent());
        assertNull(targetLog.get().operatorNickname());
    }

    @Test
    @DisplayName("操作人昵称空白时，operatorNickname 为 null")
    void operatorNicknameBlankReturnsNull() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        UserAccountEntity userWithBlankNickname = new UserAccountEntity();
        userWithBlankNickname.setTenantId(tenantId);
        userWithBlankNickname.setUsername("blanknick");
        userWithBlankNickname.setPasswordHash("test");
        userWithBlankNickname.setNickname("   ");
        userWithBlankNickname.setStatus("ENABLED");
        userWithBlankNickname.setDeleted(0);
        userAccountMapper.insert(userWithBlankNickname);

        WorkOrderLogEntity logWithBlankNickname = new WorkOrderLogEntity();
        logWithBlankNickname.setTenantId(tenantId);
        logWithBlankNickname.setWorkOrderId(adminWorkOrder.getId());
        logWithBlankNickname.setActionType("TEST");
        logWithBlankNickname.setOperatorUserId(userWithBlankNickname.getId());
        logWithBlankNickname.setFromStatus("PENDING_ASSIGN");
        logWithBlankNickname.setToStatus("PENDING_PROCESS");
        logWithBlankNickname.setRemark("test");
        workOrderLogMapper.insert(logWithBlankNickname);

        var logs = workOrderService.listLogs(adminWorkOrder.getId(), 1, 10);
        var targetLog = logs.getRecords().stream()
                .filter(l -> l.operatorUserId() != null && l.operatorUserId().equals(userWithBlankNickname.getId()))
                .findFirst();

        assertTrue(targetLog.isPresent());
        assertNull(targetLog.get().operatorNickname());
    }

    @Test
    @DisplayName("operatorUserId 为 null 时，operatorNickname 也为 null")
    void operatorUserIdNullReturnsNullNickname() {
        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));

        WorkOrderLogEntity logWithNullOperator = new WorkOrderLogEntity();
        logWithNullOperator.setTenantId(tenantId);
        logWithNullOperator.setWorkOrderId(adminWorkOrder.getId());
        logWithNullOperator.setActionType("SYSTEM");
        logWithNullOperator.setOperatorUserId(null);
        logWithNullOperator.setFromStatus("PROCESSING");
        logWithNullOperator.setToStatus("DONE");
        logWithNullOperator.setRemark("system auto process");
        workOrderLogMapper.insert(logWithNullOperator);

        var logs = workOrderService.listLogs(adminWorkOrder.getId(), 1, 10);
        var targetLog = logs.getRecords().stream()
                .filter(l -> l.operatorUserId() == null)
                .findFirst();

        assertTrue(targetLog.isPresent());
        assertNull(targetLog.get().operatorNickname());
    }

    @Test
    @DisplayName("工单完工后处理备注仅记录日志，不写回工单 description")
    void completeWorkOrderDoesNotUpdateDescription() {
        String originalDescription = "原始的工单问题描述";
        String processRemark = "这是处理备注，不应该写回 description";

        WorkOrderEntity workOrder = new WorkOrderEntity();
        workOrder.setTenantId(tenantId);
        workOrder.setProjectId(projectId);
        workOrder.setOrderNo("WO" + System.currentTimeMillis());
        workOrder.setTitle("测试工单");
        workOrder.setDescription(originalDescription);
        workOrder.setPriority("MEDIUM");
        workOrder.setStatus("PROCESSING");
        workOrder.setReporterUserId(adminUser.getId());
        workOrder.setAssigneeUserId(maintainerUser.getId());
        workOrder.setDeleted(0);
        workOrderMapper.insert(workOrder);

        setCurrentUser(maintainerUser, List.of("MAINTAINER"));

        var request = new WorkOrderActionRequest(processRemark, null);
        var result = workOrderService.complete(workOrder.getId(), request);

        WorkOrderEntity updatedWorkOrder = workOrderMapper.selectById(workOrder.getId());
        assertEquals(originalDescription, updatedWorkOrder.getDescription());
        assertNotEquals(processRemark, updatedWorkOrder.getDescription());

        var logs = workOrderService.listLogs(workOrder.getId(), 1, 10);
        var completeLog = logs.getRecords().stream()
                .filter(l -> "COMPLETE".equals(l.actionType()))
                .findFirst();
        assertTrue(completeLog.isPresent());
        assertEquals(processRemark, completeLog.get().remark());
    }
}
