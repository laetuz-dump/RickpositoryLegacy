package id.neotica.rickpositorylegacy.data;

import id.neotica.rickpositorylegacy.domain.CharacterApiResponse;
import id.neotica.rickpositorylegacy.utils.Constants;
import io.reactivex.Single;
import retrofit2.http.GET;

public interface ApiService {
    @GET(Constants.CHARACTER_PATH)
    Single<CharacterApiResponse> getCharacters();
}
