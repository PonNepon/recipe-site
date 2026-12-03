package com.example.recipesite.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    /** Оценка от 1 до 5 */
    private int rating;

    @Column(name = "review_text", length = 2000)
    private String text;

    private LocalDateTime createdAt = LocalDateTime.now();

    /** Когда автор последний раз изменил отзыв (null — не менял) */
    private LocalDateTime editedAt;

    /** Ответ администратора на отзыв (null, если ответа нет) */
    @Column(name = "admin_reply", length = 2000)
    private String adminReply;

    private LocalDateTime repliedAt;

    /**
     * Видел ли автор ответ: false — ответ новый (показываем уведомление),
     * true или null — уже просмотрен (null у ответов, оставленных до появления уведомлений).
     */
    private Boolean replySeen;

    public Review() {
    }

    public boolean isReplyUnseen() {
        return Boolean.FALSE.equals(replySeen);
    }

    public Long getId() { return id; }
    public Recipe getRecipe() { return recipe; }
    public void setRecipe(Recipe recipe) { this.recipe = recipe; }
    public User getAuthor() { return author; }
    public void setAuthor(User author) { this.author = author; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getEditedAt() { return editedAt; }
    public void setEditedAt(LocalDateTime editedAt) { this.editedAt = editedAt; }
    public String getAdminReply() { return adminReply; }
    public void setAdminReply(String adminReply) { this.adminReply = adminReply; }
    public LocalDateTime getRepliedAt() { return repliedAt; }
    public void setRepliedAt(LocalDateTime repliedAt) { this.repliedAt = repliedAt; }
    public Boolean getReplySeen() { return replySeen; }
    public void setReplySeen(Boolean replySeen) { this.replySeen = replySeen; }
}