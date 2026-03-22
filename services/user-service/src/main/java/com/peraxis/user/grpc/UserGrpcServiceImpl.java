package com.peraxis.user.grpc;

import com.peraxis.user.entity.User;
import com.peraxis.user.entity.UserAddress;
import com.peraxis.user.repository.UserAddressRepository;
import com.peraxis.user.repository.UserRepository;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.Optional;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class UserGrpcServiceImpl extends UserGrpcServiceGrpc.UserGrpcServiceImplBase {

    private final UserRepository userRepository;
    private final UserAddressRepository addressRepository;

    @Override
    public void getUserById(GetUserRequest request,
                            StreamObserver<UserResponse> responseObserver) {
        log.debug("gRPC getUserById: userId={}", request.getUserId());

        Optional<User> userOpt = userRepository.findById(request.getUserId());

        UserResponse response;
        if (userOpt.isPresent()) {
            User u = userOpt.get();
            response = UserResponse.newBuilder()
                .setUserId(u.getId())
                .setEmail(u.getEmail())
                .setName(u.getName())
                .setPhone(u.getPhone() != null ? u.getPhone() : "")
                .setAvatarUrl(u.getAvatarUrl() != null ? u.getAvatarUrl() : "")
                .setEmailVerified(u.isEmailVerified())
                .setFound(true)
                .build();
        } else {
            response = UserResponse.newBuilder().setFound(false).build();
        }

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void getAddressById(GetAddressRequest request,
                               StreamObserver<AddressResponse> responseObserver) {
        log.debug("gRPC getAddressById: addressId={}", request.getAddressId());

        long addressId;
        try {
            addressId = Long.parseLong(request.getAddressId());
        } catch (NumberFormatException e) {
            responseObserver.onNext(AddressResponse.newBuilder().setFound(false).build());
            responseObserver.onCompleted();
            return;
        }

        Optional<UserAddress> addrOpt = request.getUserId().isBlank()
            ? addressRepository.findById(addressId)
            : addressRepository.findByIdAndUserId(addressId, request.getUserId());

        AddressResponse response;
        if (addrOpt.isPresent()) {
            UserAddress a = addrOpt.get();
            response = AddressResponse.newBuilder()
                .setAddressId(String.valueOf(a.getId()))
                .setFullName(a.getFullName())
                .setPhone(a.getPhone())
                .setAddressLine1(a.getAddressLine1())
                .setAddressLine2(a.getAddressLine2() != null ? a.getAddressLine2() : "")
                .setCity(a.getCity())
                .setState(a.getState())
                .setPostalCode(a.getPostalCode())
                .setCountry(a.getCountry())
                .setIsDefault(a.isDefault())
                .setFound(true)
                .build();
        } else {
            response = AddressResponse.newBuilder().setFound(false).build();
        }

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
