package org.ayudapy;

import androidx.lifecycle.MutableLiveData;

import org.ayudapy.api.Api;
import org.ayudapy.api.ApiBuilder;
import org.ayudapy.api.HelpRequest;
import org.ayudapy.api.HelpRequests;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Repository {

    private Api api = ApiBuilder.INSTANCE.build();

    public MutableLiveData<HelpRequest> getHelpRequest(int id) {
        MutableLiveData<HelpRequest> newsData = new MutableLiveData<>();

        api.getHelpRequest(id).enqueue(new Callback<HelpRequest>() {

            @Override
            public void onResponse(Call<HelpRequest> call, Response<HelpRequest> response) {
                if (response.isSuccessful()) {
                    newsData.setValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<HelpRequest> call, Throwable t) {
                newsData.setValue(null);
            }
        });

        return newsData;
    }

    public MutableLiveData<HelpRequests> getHelpRequests(String boundary) {
        MutableLiveData<HelpRequests> newsData = new MutableLiveData<>();

        api.getHelpRequests(boundary).enqueue(new Callback<HelpRequests>() {

            @Override
            public void onResponse(Call<HelpRequests> call, Response<HelpRequests> response) {
                if (response.isSuccessful()) {
                    newsData.setValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<HelpRequests> call, Throwable t) {
                newsData.setValue(null);
            }
        });

        return newsData;
    }
}