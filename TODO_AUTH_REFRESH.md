# TODO: Implement Automatic Token Refresh

## Problem
Currently, the access token expires after 30 minutes, causing users to get authentication errors and requiring manual re-login. This creates a poor user experience.

## Solution Required
Implement automatic token refresh so users never need to manually log in again after their initial authentication.

## Technical Details

### Current Configuration
- **Access Token Expiry**: 30 minutes (`jwt_access_exp_minutes: 30` in `backend/app/config.py`)
- **Refresh Token Expiry**: 14 days (`jwt_refresh_exp_minutes: 20160` in `backend/app/config.py`)

### Implementation Steps

1. **Client-Side Token Refresh Logic** (Android App)
   - Monitor access token expiration time
   - Before making API calls, check if access token is about to expire (e.g., within 5 minutes)
   - If expiring soon, automatically call refresh token endpoint to get new access token
   - Store new access token and update all pending requests
   - Implement retry logic for 401 errors to attempt token refresh before failing

2. **Interceptor Implementation**
   - Add an HTTP interceptor that:
     - Detects 401 "Invalid authentication" responses
     - Attempts to refresh the token using the refresh token
     - Retries the original failed request with the new access token
     - Only fails if refresh token is also invalid/expired

3. **Background Token Refresh**
   - Consider implementing a background service that refreshes tokens proactively
   - Refresh access token every ~25 minutes (before 30-minute expiry)
   - This prevents any API calls from ever encountering expired tokens

4. **Token Storage**
   - Ensure both access and refresh tokens are securely stored
   - Update `UserPreferences.kt` to store token expiration timestamps
   - Add methods to check token validity

5. **Error Handling**
   - Only require manual login if:
     - Refresh token has expired (after 14 days)
     - Refresh token is invalid
     - User explicitly logs out
   - Show clear messaging if re-authentication is truly needed

## Files to Modify

### Android App
- `Hubi/app/src/main/java/com/africapoa/hubi/data/auth/AuthRepository.kt` - Add token refresh logic
- `Hubi/app/src/main/java/com/africapoa/hubi/network/` - Add HTTP interceptor for automatic refresh
- `Hubi/app/src/main/java/com/africapoa/hubi/preferences/UserPreferences.kt` - Store token expiry times

### Backend (if needed)
- Ensure refresh token endpoint exists and works correctly
- Verify token validation logic

## Expected Behavior
- User logs in once
- Access token refreshes automatically in background every ~25 minutes
- User never sees authentication errors or login prompts for 14 days
- After 14 days, refresh token expires and user is prompted to log in again with clear messaging

## Priority
**High** - This significantly impacts user experience and app usability.

## Related Issues
- Provider registration fails with "Invalid authentication" error after 30 minutes of app usage
- Users forced to re-enter credentials frequently
