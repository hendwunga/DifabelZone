package difabelzone.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.config.WebSocketSessionManager;
import difabelzone.backend.dto.response.ConversationDTO;
import difabelzone.backend.dto.response.MessageDTO;
import difabelzone.backend.entity.Message;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.MessageRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.MessageServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock private MessageRepository messageRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WebSocketSessionManager sessionManager;
    @Mock private ObjectMapper objectMapper;

    @InjectMocks
    private MessageServiceImpl messageService;

    private User user(Long id, String name) {
        User u = new User();
        u.setUserId(id);
        u.setUserName(name);
        return u;
    }

    @Test
    void sendMessage_persistsAndPushesOverWebSocket() throws Exception {
        User sender = user(1L, "user1");
        User receiver = user(2L, "seller1");
        Product product = new Product();
        product.setProductId(10L);
        Message saved = new Message();
        saved.setMessageId(100L);
        saved.setSender(sender);
        saved.setReceiver(receiver);
        saved.setProduct(product);
        saved.setContent("Halo");
        saved.setRead(false);
        saved.setSentAt(LocalDateTime.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(messageRepository.save(any(Message.class))).thenReturn(saved);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"type\":\"CHAT_MESSAGE\"}");

        MessageDTO dto = messageService.sendMessage(1L, 2L, 10L, "Halo");

        assertThat(dto.messageId()).isEqualTo(100L);
        assertThat(dto.content()).isEqualTo("Halo");
        verify(messageRepository).save(any(Message.class));
        verify(sessionManager).sendToUser(eq(1L), eq("{\"type\":\"CHAT_MESSAGE\"}"));
        verify(sessionManager).sendToUser(eq(2L), eq("{\"type\":\"CHAT_MESSAGE\"}"));
    }

    @Test
    void sendMessage_senderNotFound_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> messageService.sendMessage(99L, 2L, null, "hi"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(messageRepository, never()).save(any());
    }

    @Test
    void sendMessage_receiverNotFound_throws() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, "u")));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> messageService.sendMessage(1L, 99L, null, "hi"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(messageRepository, never()).save(any());
    }

    @Test
    void getConversation_returnsMessagesAscending() {
        User u1 = user(1L, "user1");
        User u2 = user(2L, "seller1");
        Product product = new Product();
        product.setProductId(10L);
        product.setProductName("Batik");

        Message m1 = new Message();
        m1.setMessageId(1L);
        m1.setSender(u1);
        m1.setReceiver(u2);
        m1.setProduct(product);
        m1.setContent("A");
        Message m2 = new Message();
        m2.setMessageId(2L);
        m2.setSender(u2);
        m2.setReceiver(u1);
        m2.setProduct(product);
        m2.setContent("B");

        when(messageRepository.findConversation(1L, 2L)).thenReturn(List.of(m1, m2));

        List<MessageDTO> result = messageService.getConversation(1L, 2L, 10L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).content()).isEqualTo("A");
        assertThat(result.get(1).content()).isEqualTo("B");
        assertThat(result.get(0).productId()).isEqualTo(10L);
    }

    @Test
    void buildConversations_tracksUnreadPerConversation() {
        User u1 = user(1L, "user1");
        User u2 = user(2L, "seller1");
        User u3 = user(3L, "admin");

        Message unreadFromSeller = new Message();
        unreadFromSeller.setSender(u2);
        unreadFromSeller.setReceiver(u1);
        unreadFromSeller.setContent("hai");
        unreadFromSeller.setRead(false);
        unreadFromSeller.setSentAt(LocalDateTime.now());

        Message readFromSeller = new Message();
        readFromSeller.setSender(u2);
        readFromSeller.setReceiver(u1);
        readFromSeller.setContent("hai lagi");
        readFromSeller.setRead(true);
        readFromSeller.setSentAt(LocalDateTime.now().minusMinutes(1));

        Message unreadFromAdmin = new Message();
        unreadFromAdmin.setSender(u3);
        unreadFromAdmin.setReceiver(u1);
        unreadFromAdmin.setContent("admin hai");
        unreadFromAdmin.setRead(false);
        unreadFromAdmin.setSentAt(LocalDateTime.now().minusMinutes(2));

        when(messageRepository.findByUserInvolved(1L))
                .thenReturn(List.of(unreadFromSeller, readFromSeller, unreadFromAdmin));
        when(userRepository.findById(2L)).thenReturn(Optional.of(u2));
        when(userRepository.findById(3L)).thenReturn(Optional.of(u3));

        List<ConversationDTO> conversations = messageService.getConversations(1L);

        assertThat(conversations).hasSize(2);
        ConversationDTO seller = conversations.stream()
                .filter(c -> c.userId() == 2L).findFirst().orElseThrow();
        ConversationDTO admin = conversations.stream()
                .filter(c -> c.userId() == 3L).findFirst().orElseThrow();
        assertThat(seller.unreadCount()).isEqualTo(1L);
        assertThat(admin.unreadCount()).isEqualTo(1L);
        assertThat(seller.lastMessage()).isEqualTo("hai");
    }

    @Test
    void markAsRead_savesReadFlag() {
        User sender = user(1L, "a");
        User receiver = user(2L, "b");
        Message message = new Message();
        message.setMessageId(5L);
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setRead(false);

        when(messageRepository.findById(5L)).thenReturn(Optional.of(message));

        messageService.markAsRead(5L);

        assertThat(message.isRead()).isTrue();
        verify(messageRepository).save(message);
    }

    @Test
    void markAsRead_notFound_throws() {
        when(messageRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> messageService.markAsRead(9L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
