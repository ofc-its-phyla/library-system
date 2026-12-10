package et.tvti.library.catalog;

import et.tvti.library.catalog.dto.CopyRequest;
import et.tvti.library.catalog.dto.CopyResponse;
import et.tvti.library.catalog.dto.CopyStatusRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/copies")
@RequiredArgsConstructor
public class CopyController {

  private final CopyService copyService;

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public CopyResponse update(@PathVariable Long id, @Valid @RequestBody CopyRequest request) {
    return copyService.update(id, request);
  }

  @PatchMapping("/{id}/status")
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public CopyResponse changeStatus(
      @PathVariable Long id, @Valid @RequestBody CopyStatusRequest request) {
    return copyService.changeStatus(id, request);
  }
}
