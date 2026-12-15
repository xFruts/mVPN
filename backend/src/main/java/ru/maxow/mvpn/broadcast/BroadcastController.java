package ru.maxow.mvpn.broadcast;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.RestController;
import ru.maxow.mvpn.api.BroadcastsApi;
import ru.maxow.mvpn.model.BroadcastRequestDto;
import ru.maxow.mvpn.model.BroadcastResponseDto;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BroadcastController implements BroadcastsApi {

  BroadcastService broadcastService;

  @Override
  public BroadcastResponseDto sendBroadcast(BroadcastRequestDto broadcastRequestDto) {
    return broadcastService.sendBroadcast(broadcastRequestDto);
  }
}
