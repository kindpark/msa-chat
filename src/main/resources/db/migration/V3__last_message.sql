alter table chat_rooms add column last_message_id bigint;

update chat_rooms r
join(
    select
        room_id,
        max(id) as last_id
    from chat_messages
    group by room_id
) m on r.id = m.room_id
set r.last_message_id = m.last_id;