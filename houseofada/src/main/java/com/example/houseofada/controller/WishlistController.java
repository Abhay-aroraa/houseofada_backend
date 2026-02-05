package com.example.houseofada.controller;

import com.example.houseofada.dto.WishlistResponse;
import com.example.houseofada.service.WishlistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class WishlistController {

    private final WishlistService wishlistService;

    // ✅ UNCHANGED
    @PostMapping("/add/{productId}")
    public ResponseEntity<?> addToWishlist(
            @PathVariable Long productId,
            Principal principal
    ) {

        log.info("🛒 [ADD TO WISHLIST] Request received for productId={} by user={}",
                productId, principal.getName());

        try {
            String message = wishlistService.addToWishlist(principal.getName(), productId);
            log.info("✅ Wishlist add successful for user={} | productId={}",
                    principal.getName(), productId);
            return ResponseEntity.ok(Map.of("message", message));
        } catch (Exception e) {
            log.error("❌ Error adding productId={} to wishlist for user={} | Error={}",
                    productId, principal.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // 🔧 FIXED (returns DTO list directly)
    @GetMapping
    public ResponseEntity<List<WishlistResponse>> getWishlist(Principal principal) {

        log.info("📦 [GET WISHLIST] Request received for user={}", principal.getName());

        List<WishlistResponse> wishlist =
                wishlistService.getWishlistItems(principal.getName());

        log.info("✅ Wishlist fetched successfully for user={} | Total items={}",
                principal.getName(), wishlist.size());

        return ResponseEntity.ok(wishlist);
    }

    // ✅ UNCHANGED
    @DeleteMapping("/remove/{productId}")
    public ResponseEntity<?> removeFromWishlist(
            @PathVariable Long productId,
            Principal principal
    ) {

        log.info("🗑️ [REMOVE FROM WISHLIST] Request received for productId={} by user={}",
                productId, principal.getName());

        try {
            String message = wishlistService.removeFromWishlist(principal.getName(), productId);
            log.info("✅ Wishlist remove successful for user={} | productId={}",
                    principal.getName(), productId);
            return ResponseEntity.ok(Map.of("message", message));
        } catch (Exception e) {
            log.error("❌ Error removing productId={} from wishlist for user={} | Error={}",
                    productId, principal.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
