package com.moit.server.friendgroup;

import com.moit.server.common.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 친구 묶음. 바꾸는 요청도 전체 목록을 돌려줘서 프론트가 그대로 다시 그리면 된다 */
@RestController
@RequestMapping("/api/friend-groups")
@RequiredArgsConstructor
public class FriendGroupController {

    private final FriendGroupService service;

    @GetMapping
    public FriendGroupsResponse list(@LoginUser Long me) {
        return service.list(me);
    }

    @PostMapping
    public FriendGroupsResponse create(@LoginUser Long me, @Valid @RequestBody FriendGroupRequest req) {
        return service.create(me, req);
    }

    @PutMapping("/{id}")
    public FriendGroupsResponse update(@LoginUser Long me, @PathVariable Long id, @Valid @RequestBody FriendGroupRequest req) {
        return service.update(me, id, req);
    }

    @DeleteMapping("/{id}")
    public FriendGroupsResponse delete(@LoginUser Long me, @PathVariable Long id) {
        return service.delete(me, id);
    }
}
