package com.drive.drive.item;

import com.drive.drive.common.exception.ForbiddenException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Only the web layer: the controller, the real security rules and GlobalExceptionHandler.
 * ItemService is a mock, so no database is needed.
 */
@WebMvcTest(ItemController.class)
@Import(SecurityConfig.class)
class ItemControllerTest {

    private static final long USER_ID = 7L;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ItemService itemService;

    // the resource server needs one; jwt() below skips the real decoding
    @MockitoBean
    JwtDecoder jwtDecoder;

    // a request with a token whose subject is the user id, as JwtService writes it
    private static RequestPostProcessor user() {
        return jwt().jwt(token -> token.subject(String.valueOf(USER_ID)));
    }

    private static ItemResponse folder(long id, String name) {
        return new ItemResponse(id, null, USER_ID, ItemType.FOLDER, name, null, null, null, Instant.now(), null);
    }

    @Test
    void noToken_is401() throws Exception {
        mvc.perform(get("/api/items")).andExpect(status().isUnauthorized());
        verifyNoInteractions(itemService);
    }

    @Test
    void list_passesTheUserFromTheTokenAndTheQuery() throws Exception {
        when(itemService.list(USER_ID, 3L, 1, 50, "name,asc"))
                .thenReturn(new PageResponse<>(List.of(folder(4, "Photos")), 1, 50, 51, 2));

        mvc.perform(get("/api/items").with(user())
                        .param("parentId", "3").param("page", "1").param("size", "50").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Photos"))
                .andExpect(jsonPath("$.items[0].type").value("FOLDER"))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void createFolder_is201() throws Exception {
        when(itemService.createFolder(eq(USER_ID), any(FolderRequest.class))).thenReturn(folder(10, "Invoices"));

        mvc.perform(post("/api/folders").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Invoices\",\"parentId\":null}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Invoices"));

        verify(itemService).createFolder(USER_ID, new FolderRequest("Invoices", null));
    }

    @Test
    void createFolder_blankName_is400WithTheField_andTheServiceIsNeverCalled() throws Exception {
        mvc.perform(post("/api/folders").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").exists());

        verifyNoInteractions(itemService);
    }

    @Test
    void findById_unknownOrHidden_is404ProblemDetail() throws Exception {
        when(itemService.findById(USER_ID, 99L)).thenThrow(new NotFoundException("Item not found"));

        mvc.perform(get("/api/items/99").with(user()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Item not found"));
    }

    @Test
    void findById_notANumber_is400() throws Exception {
        mvc.perform(get("/api/items/abc").with(user())).andExpect(status().isBadRequest());
    }

    @Test
    void rename_withoutTheRole_is403() throws Exception {
        when(itemService.rename(eq(USER_ID), eq(5L), any(RenameRequest.class)))
                .thenThrow(new ForbiddenException("You need editor access"));

        mvc.perform(patch("/api/items/5").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New name\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You need editor access"));
    }

    @Test
    void move_toTheRoot_sendsANullParent() throws Exception {
        when(itemService.move(eq(USER_ID), eq(5L), any(MoveRequest.class))).thenReturn(folder(5, "Moved"));

        mvc.perform(post("/api/items/5/move").with(user())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":null}"))
                .andExpect(status().isOk());

        verify(itemService).move(eq(USER_ID), eq(5L), eq(new MoveRequest(null)));
    }

    @Test
    void unknownApiUrl_withoutToken_is401() throws Exception {
        // a forgotten URL is closed, not open
        mvc.perform(get("/api/anything-else")).andExpect(status().isUnauthorized());
        verifyNoInteractions(itemService);
    }
}
