package com.edmo360.audit;

import com.edmo360.auth.UserRepository;
import com.edmo360.auth.UserView;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only on purpose: nothing in the API can write, change or delete history directly. */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService audit;
    private final UserRepository users;

    public AuditController(AuditService audit, UserRepository users) {
        this.audit = audit;
        this.users = users;
    }

    @GetMapping
    public AuditPage search(AuditFilter filter,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "25") int size) {
        return audit.search(filter, page, size);
    }

    /** People to filter by. */
    @GetMapping("/users")
    public List<UserView> users() {
        return users.findAll(Sort.by("fullName")).stream().map(UserView::of).toList();
    }
}
