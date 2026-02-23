package com.blog.service;

import com.blog.model.Post;
import com.blog.model.User;
import com.blog.repository.PostRepository;
import com.blog.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class PostService {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * 获取所有文章，按创建时间倒序
     */
    public List<Post> getAllPosts() {
        return postRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * 根据ID获取文章
     */
    public Optional<Post> getPostById(Long id) {
        return postRepository.findById(id);
    }

    /**
     * 获取指定用户的所有文章
     */
    public List<Post> getPostsByAuthorId(Long authorId) {
        return postRepository.findByAuthorIdOrderByCreatedAtDesc(authorId);
    }

    /**
     * 创建新文章
     */
    @Transactional
    public Post createPost(String title, String content, Long authorId) {
        Optional<User> userOptional = userRepository.findById(authorId);
        if (userOptional.isEmpty()) {
            throw new RuntimeException("作者用户不存在");
        }

        Post post = new Post();
        post.setTitle(title);
        post.setContent(content);
        post.setAuthor(userOptional.get());

        return postRepository.save(post);
    }

    /**
     * 更新文章
     * 会检查操作用户是否为文章作者
     */
    @Transactional
    public Post updatePost(Long postId, String title, String content, Long currentUserId) {
        Optional<Post> postOptional = postRepository.findById(postId);
        if (postOptional.isEmpty()) {
            throw new RuntimeException("文章不存在");
        }

        Post post = postOptional.get();

        // 检查是否是作者本人
        if (!post.getAuthor().getId().equals(currentUserId)) {
            throw new RuntimeException("无权修改此文章");
        }

        post.setTitle(title);
        post.setContent(content);

        return postRepository.save(post);
    }

    /**
     * 删除文章
     * 会检查操作用户是否为文章作者
     */
    @Transactional
    public void deletePost(Long postId, Long currentUserId) {
        Optional<Post> postOptional = postRepository.findById(postId);
        if (postOptional.isEmpty()) {
            throw new RuntimeException("文章不存在");
        }

        Post post = postOptional.get();

        // 检查是否是作者本人
        if (!post.getAuthor().getId().equals(currentUserId)) {
            throw new RuntimeException("无权删除此文章");
        }

        postRepository.delete(post);
    }

    /**
     * 检查用户是否有权限操作文章
     */
    public boolean isPostOwner(Long postId, Long userId) {
        Optional<Post> postOptional = postRepository.findById(postId);
        return postOptional.isPresent() && postOptional.get().getAuthor().getId().equals(userId);
    }

    /**
     * 文章是否存在
     */
    public boolean existsById(Long id) {
        return postRepository.existsById(id);
    }
}
