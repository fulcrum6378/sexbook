
// constants
const API_BASE_URL = location.protocol == 'file:' ? 'http://192.168.1.20:8447/' : '';
const API_TIMEOUT = 10000;

$.ajax({
    url: API_BASE_URL + 'report?page=' + 1,
    dataType: 'json',
    success: (reports) => {
        // TODO
    },
    error: () => {
    },
    timeout: API_TIMEOUT,
});
