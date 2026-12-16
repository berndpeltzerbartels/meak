package dev.meak.systemtests.smoke;

import dev.meak.mongodb.MongoCrudRepository;

@MongoSmokeRepositoryProxy
interface MongoSmokeRepository extends MongoCrudRepository<SmokeDocument, String> {
}
