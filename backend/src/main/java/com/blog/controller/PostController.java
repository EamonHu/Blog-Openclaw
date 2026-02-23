package com.blog.controller;

import com.blog.dto.MessageResponse;
import com.blog.model.Post;
import com.blog.model.User;
import com.blog.repository.PostRepository;
import com.blog.repository.UserRepository;
import com.blog.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private UserRepository userRepository;

    // 获取所有文章（公开）
    @GetMapping
    public ResponseEntity<List<Post>> getAllPosts() {
        List<Post> posts = postRepository.findAllByOrderByCreatedAtDesc();
        return ResponseEntity.ok(posts);
    }

    // 获取单篇文章详情（公开）
    @GetMapping("/{id}")
    public ResponseEntity<?> getPostById(@PathVariable Long id) {
        Optional<Post> postOptional = postRepository.findById(id);
        if (postOptional.isPresent()) {
            return ResponseEntity.ok(postOptional.get());
        } else {
            return ResponseEntity.status(404).body(new MessageResponse("文章不存在"));
        }
    }

    // 创建文章（需要认证）
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> createPost(@Valid @RequestBody PostRequest postRequest,
                                        Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        Optional<User> userOptional = userRepository.findById(userDetails.getId());

        if (userOptional.isEmpty()) {
            return ResponseEntity.badRequest().body(new MessageResponse("用户不存在"));
        }

        Post post = new Post();
        post.setTitle(postRequest.getTitle());
        post.setContent(postRequest.getContent());
        post.setAuthor(userOptional.get());

        Post savedPost = postRepository.save(post);
        return ResponseEntity.ok(savedPost);
    }

    // 更新文章（需要认证，只能更新自己的文章）
    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> updatePost(@PathVariable Long id,
                                        @Valid @RequestBody PostRequest postRequest,
                                        Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        Optional<Post> postOptional = postRepository.findById(id);
        if (postOptional.isEmpty()) {
            return ResponseEntity.status(404).body(new MessageResponse("文章不存在"));
        }

        Post post = postOptional.get();

        // 检查是否是作者本人
        if (!post.getAuthor().getId().equals(userDetails.getId())) {
            return ResponseEntity.status(403).body(new MessageResponse("无权修改此文章"));
        }

        post.setTitle(postRequest.getTitle());
        post.setContent(postRequest.getContent());

        Post updatedPost = postRepository.save(post);
        return ResponseEntity.ok(updatedPost);
    }

    // 删除文章（需要认证，只能删除自己的文章）
    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> deletePost(@PathVariable Long id, Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        Optional<Post> postOptional = postRepository.findById(id);
        if (postOptional.isEmpty()) {
            return ResponseEntity.status(404).body(new MessageResponse("文章不存在"));
        }

        Post post = postOptional.get();

        // 检查是否是作者本人
        if (!post.getAuthor().getId().equals(userDetails.getId())) {
            return ResponseEntity.status(403).body(new MessageResponse("无权删除此文章"));
        }

        postRepository.delete(post);
        return ResponseEntity.ok(new MessageResponse("文章删除成功"));
    }

    // 获取当前用户的所有文章（需要认证）
    @GetMapping("/my-posts")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Post>> getMyPosts(Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        List<Post> posts = postRepository.findByAuthorIdOrderByCreatedAtDesc(userDetails.getId());
        return ResponseEntity.ok(posts);
    }

    // 请求DTO
    public static class PostRequest {
        @NotBlank(message = "标题不能为空")
        @Size(min = 1, max = 200, message = "标题长度必须在1-200字符之间")
        private String title;

        @NotBlank(message = "内容不能为空")
        @Size(min = 1, max = 10000, message = "内容长度必须在1-10000字符之间")
        private String content;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
