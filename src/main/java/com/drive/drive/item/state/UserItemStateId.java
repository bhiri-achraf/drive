package com.drive.drive.item.state;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable                 // not a table: its fields live inside another entity's table
@Getter
@NoArgsConstructor          // Hibernate needs it
@AllArgsConstructor         // lets you write new UserItemStateId(5L, 12L)
@EqualsAndHashCode
public class UserItemStateId  implements Serializable {
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "item_id")
    private Long itemId;





}
