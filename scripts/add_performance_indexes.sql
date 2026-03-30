ALTER TABLE notification
    ADD INDEX idx_notification_receiver_action_time (receiver_id, action_type, create_time),
    ADD INDEX idx_notification_receiver_read (receiver_id, is_read),
    ADD INDEX idx_notification_receiver_id (receiver_id, id);

ALTER TABLE audit_log
    ADD INDEX idx_audit_log_artwork_time (artwork_id, audit_time),
    ADD INDEX idx_audit_log_admin_time (admin_id, audit_time);

ALTER TABLE artwork_like
    ADD INDEX idx_artwork_like_user_artwork (user_id, artwork_id),
    ADD INDEX idx_artwork_like_artwork_time (artwork_id, create_time);

ALTER TABLE artwork_view
    ADD INDEX idx_artwork_view_user_time (user_id, view_time),
    ADD INDEX idx_artwork_view_artwork_time (artwork_id, view_time);

ALTER TABLE comment
    ADD INDEX idx_comment_artwork_time (artwork_id, create_time),
    ADD INDEX idx_comment_root_time (root_id, create_time),
    ADD INDEX idx_comment_parent_time (parent_id, create_time);

ALTER TABLE chat_conversation
    ADD INDEX idx_chat_conversation_user1_last_time (user1_id, last_message_time),
    ADD INDEX idx_chat_conversation_user2_last_time (user2_id, last_message_time),
    ADD UNIQUE INDEX uk_chat_conversation_user_pair (user1_id, user2_id);

ALTER TABLE chat_message
    ADD INDEX idx_chat_message_conversation_time (conversation_id, send_time),
    ADD INDEX idx_chat_message_receiver_read (receiver_id, is_read);

ALTER TABLE artwork
    ADD INDEX idx_artwork_status_create_time (status, create_time),
    ADD INDEX idx_artwork_status_hot_time (status, hot_score, last_active_time),
    ADD INDEX idx_artwork_author_create_time (author_id, create_time),
    ADD INDEX idx_artwork_category_status_time (category_id, status, create_time);
