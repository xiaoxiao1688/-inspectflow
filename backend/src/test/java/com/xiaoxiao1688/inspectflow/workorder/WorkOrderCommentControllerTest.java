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
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCommentCreateRequest;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderCommentEntity;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderCommentMapper;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WorkOrderCommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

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

    private UserAccountEntity adminUser;
    private UserAccountEntity maintainerUser;
    private UserAccountEntity regularUser;

    @BeforeEach
    void setUp() {
        RoleEntity adminRole = createRole("TENANT_ADMIN", "租户管理员");
        RoleEntity maintainerRole = createRole("MAINTAINER", "维修人员");
        RoleEntity userRole = createRole("USER", "普通用户");

        adminUser = createUser("admin", "系统管理员");
        maintainerUser = createUser("maintainer", "维修人员小王");
        regularUser = createUser("user", "普通用户小李");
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
        mockMvc.perform(post("/api/v1/work-orders/" + adminWorkOrder.getId() + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new WorkOrderCommentCreateRequest("评论内容"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/comments")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("管理员可以创建评论")
    void adminCanCreateComment() throws Exception {
        var request = new WorkOrderCommentCreateRequest("管理员的评论");

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertNotNull(response.get("data").get("id"));
        assertEquals("管理员的评论", response.get("data").get("content").asText());
    }

    @Test
    @DisplayName("维修人员可以对分配给自己的工单创建评论")
    void maintainerCanCreateCommentOnAssignedWorkOrder() throws Exception {
        var request = new WorkOrderCommentCreateRequest("维修人员的评论");

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + maintainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertEquals("维修人员的评论", response.get("data").get("content").asText());
    }

    @Test
    @DisplayName("普通用户可以对自己报告的工单创建评论")
    void regularUserCanCreateCommentOnOwnWorkOrder() throws Exception {
        var request = new WorkOrderCommentCreateRequest("报修人的评论");

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertEquals("报修人的评论", response.get("data").get("content").asText());
    }

    @Test
    @DisplayName("越权创建评论返回 work order not found")
    void unauthorizedCreateCommentReturnsNotFound() throws Exception {
        var request = new WorkOrderCommentCreateRequest("越权评论");

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + anotherUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertNotEquals(0, response.get("code").asInt());
        assertTrue(response.get("message").asText().contains("work order not found"));
    }

    @Test
    @DisplayName("创建评论时内容为空返回 HTTP 400 和错误码 4001")
    void createCommentWithBlankContentReturnsError() throws Exception {
        var request = new WorkOrderCommentCreateRequest("   ");

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(4001, response.get("code").asInt());
        assertTrue(response.get("message").asText().contains("content cannot be blank"));
    }

    @Test
    @DisplayName("创建评论时内容超长返回 HTTP 400 和错误码 4001")
    void createCommentWithTooLongContentReturnsError() throws Exception {
        String tooLongContent = "a".repeat(1001);
        var request = new WorkOrderCommentCreateRequest(tooLongContent);

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(4001, response.get("code").asInt());
        assertTrue(response.get("message").asText().contains("content must be at most 1000 characters"));
    }

    @Test
    @DisplayName("创建评论时内容正好 1000 字符正常成功")
    void createCommentWithMaxLengthContentSucceeds() throws Exception {
        String maxContent = "a".repeat(1000);
        var request = new WorkOrderCommentCreateRequest(maxContent);

        MvcResult result = mockMvc.perform(post("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertNotNull(response.get("data").get("id"));
    }

    @Test
    @DisplayName("管理员可以查看任意工单的评论")
    void adminCanViewAnyWorkOrderComments() throws Exception {
        createComment(regularUserWorkOrder.getId(), adminUser.getId(), "评论1");
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "评论2");

        MvcResult result = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertEquals(2, response.get("data").get("records").size());
    }

    @Test
    @DisplayName("维修人员只能查看分配给自己的工单的评论")
    void maintainerCanOnlyViewAssignedWorkOrderComments() throws Exception {
        createComment(maintainerWorkOrder.getId(), adminUser.getId(), "评论1");

        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + maintainerToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(0, response1.get("code").asInt());
        assertEquals(1, response1.get("data").get("records").size());

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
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
    @DisplayName("普通用户只能查看自己报告的工单的评论")
    void regularUserCanOnlyViewOwnWorkOrderComments() throws Exception {
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "我的评论");

        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + regularUserToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(0, response1.get("code").asInt());
        assertEquals(1, response1.get("data").get("records").size());

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + maintainerWorkOrder.getId() + "/comments")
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
    @DisplayName("越权查看评论返回 work order not found")
    void unauthorizedViewReturnsNotFound() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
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
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(4001, response1.get("code").asInt());
        assertTrue(response1.get("message").asText().contains("page must be >= 1"));

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/comments")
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
        MvcResult result1 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "0"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response1 = objectMapper.readTree(result1.getResponse().getContentAsString());
        assertEquals(4002, response1.get("code").asInt());
        assertTrue(response1.get("message").asText().contains("size must be between"));

        MvcResult result2 = mockMvc.perform(get("/api/v1/work-orders/" + adminWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "101"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response2 = objectMapper.readTree(result2.getResponse().getContentAsString());
        assertEquals(4002, response2.get("code").asInt());
    }

    @Test
    @DisplayName("评论返回包含评论人昵称")
    void commentResponseContainsCommenterNickname() throws Exception {
        createComment(regularUserWorkOrder.getId(), regularUser.getId(), "用户评论");

        MvcResult result = mockMvc.perform(get("/api/v1/work-orders/" + regularUserWorkOrder.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("code").asInt());
        assertEquals(1, response.get("data").get("records").size());

        JsonNode comment = response.get("data").get("records").get(0);
        assertEquals(regularUser.getId(), comment.get("commenterUserId").asLong());
        assertNotNull(comment.get("commenterNickname"));
        assertEquals(regularUser.getNickname(), comment.get("commenterNickname").asText());
    }
}
