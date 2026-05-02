package com.xiaoxiao1688.inspectflow.workorder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoxiao1688.inspectflow.auth.entity.RoleEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserAccountEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserRoleEntity;
import com.xiaoxiao1688.inspectflow.auth.mapper.RoleMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserAccountMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserRoleMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.auth.service.JwtTokenService;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderLogEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderLogMapper;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WorkOrderLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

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

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private ObjectMapper objectMapper;

    private Long tenantId = 1L;
    private Long projectId = 1L;

    private String adminToken;
    private String maintainerToken;
    private String regularUserToken;
    private String anotherUserToken;

    private WorkOrderEntity adminWorkOrder;
    private WorkOrderEntity maintainerWorkOrder;
    private WorkOrderEntity regularUserWorkOrder;

    @BeforeEach
    void setUp() {
        RoleEntity adminRole = createRole("TENANT_ADMIN", "租户管理员");
        RoleEntity maintainerRole = createRole("MAINTAINER", "维修人员");
        RoleEntity userRole = createRole("USER", "普通用户");

        UserAccountEntity adminUser = createUser("admin", "系统管理员");
        UserAccountEntity maintainerUser = createUser("maintainer", "维修人员小王");
        UserAccountEntity regularUser = createUser("user", "普通用户小李");
        UserAccountEntity anotherUser = createUser("another", "其他用户");

        assignRole(adminUser.getId(), adminRole.getId());
        assignRole(maintainerUser.getId(), maintainerRole.getId());
        assignRole(regularUser.getId(), userRole.getId());
        assignRole(anotherUser.getId(), userRole.getId());

        adminToken = generateToken(adminUser, List.of("TENANT_ADMIN"));
        maintainerToken = generateToken(maintainerUser, List.of("MAINTAINER"));
        regularUserToken = generateToken(regularUser, List.of("USER"));
        anotherUserToken = generateToken(anotherUser, List.of("USER"));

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

    private String generateToken(UserAccountEntity user, List<String> roles) {
        AuthUser authUser = new AuthUser(
                user.getId(),
                user.getTenantId(),
                user.getUsername(),
                user.getNickname(),
                roles
        );
        return jwtTokenService.generateToken(authUser);
    }

    @Test
    @DisplayName("未授权用户访问返回 403")
    void unauthenticatedUserReturns403() throws Exception {
        mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/logs")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("管理员可以查看任意工单的日志")
    void adminCanViewAnyWorkOrderLogs() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(0, response1.get("code").asInt());
        assertTrue(response1.get("data").get("records").size() > 0);

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response2 = objectMapper.readTree(result2.getResponse().getContentAsString());
        assertEquals(0, response2.get("code").asInt());
        assertTrue(response2.get("data").get("records").size() >= 2);
    }

    @Test
    @DisplayName("维修人员只能查看分配给自己的工单的日志")
    void maintainerCanOnlyViewAssignedWorkOrderLogs() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + maintainerToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(0, response1.get("code").asInt());
        assertTrue(response1.get("data").get("records").size() > 0);

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + maintainerToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response2 = objectMapper.readTree(result2.getResponse().getContentAsString());
        assertNotEquals(0, response2.get("code").asInt());
        assertTrue(response2.get("message").asText().contains("work order not found"));
    }

    @Test
    @DisplayName("普通用户只能查看自己报告的工单的日志")
    void regularUserCanOnlyViewOwnWorkOrderLogs() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(0, response1.get("code").asInt());
        assertTrue(response1.get("data").get("records").size() > 0);

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response2 = objectMapper.readTree(result2.getResponse().getContentAsString());
        assertNotEquals(0, response2.get("code").asInt());
        assertTrue(response2.get("message").asText().contains("work order not found"));
    }

    @Test
    @DisplayName("越权访问返回 work order not found")
    void unauthorizedAccessReturnsNotFound() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + anotherUserToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertNotEquals(0, response.get("code").asInt());
        assertTrue(response.get("message").asText().contains("work order not found"));
    }

    @Test
    @DisplayName("非法 page 参数返回错误")
    void invalidPageParamReturnsError() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(4001, response1.get("code").asInt());
        assertTrue(response1.get("message").asText().contains("page must be >= 1"));

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "-5")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response2 = objectMapper.readTree(result2.getResponse().getContentAsString());
        assertEquals(4001, response2.get("code").asInt());
    }

    @Test
    @DisplayName("非法 size 参数返回错误")
    void invalidSizeParamReturnsError() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "0"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(4002, response1.get("code").asInt());
        assertTrue(response1.get("message").asText().contains("size must be between"));

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "101"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response2 = objectMapper.readTree(result2.getResponse().getContentAsString());
        assertEquals(4002, response2.get("code").asInt());
    }

    @Test
    @DisplayName("日志返回包含操作人昵称")
    void logResponseContainsOperatorNickname() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertTrue(response.get("data").get("records").size() >= 2);

        JsonNode firstLog = response.get("data").get("records").get(0);
        assertEquals("CREATE", firstLog.get("actionType").asText());
        assertNotNull(firstLog.get("operatorNickname"));
        assertEquals("系统管理员", firstLog.get("operatorNickname").asText());
    }
}
