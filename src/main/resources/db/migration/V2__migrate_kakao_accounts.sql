insert into social_accounts (provider, subject, member_id)
select 'kakao', cast(k.kakao_id as varchar), k.member_id from kakao_accounts k
where not exists (
    select 1 from social_accounts s where s.provider = 'kakao'
      and s.subject = cast(k.kakao_id as varchar) and s.member_id = k.member_id
);
