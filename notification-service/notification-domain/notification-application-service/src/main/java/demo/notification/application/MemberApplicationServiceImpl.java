package demo.notification.application;

import demo.notification.application.mapper.NotificationDataMapper;
import demo.notification.application.ports.input.service.MemberApplicationService;
import demo.notification.application.ports.output.repository.MemberRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Validated
@RequiredArgsConstructor
@Service
public class MemberApplicationServiceImpl implements MemberApplicationService {
    private final MemberRepository members;

    private final NotificationDataMapper mapper;

    @Override
    public void update(final Change change) {
        members.save(mapper.toMember(change));
    }
}
