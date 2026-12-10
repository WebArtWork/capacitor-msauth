import Foundation
import Capacitor
import MSAL

/// The `code` of a rejected call. Keep in sync with `ErrorCode` in `src/definitions.ts`.
enum ErrorCode: String {
    case userCanceled = "USER_CANCELED"
    case noAccount = "NO_ACCOUNT"
    case invalidOptions = "INVALID_OPTIONS"
}

@objc(MsAuthPlugin)
public class MsAuthPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "MsAuthPlugin"
    public let jsName = "MsAuthPlugin"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "login", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "logout", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "logoutAll", returnType: CAPPluginReturnPromise)
    ]

    override public func load() {
        // Capacitor posts every URL the app is opened with, from both the app delegate and the scene
        // delegate, so the app does not need to forward MSAL redirects itself.
        NotificationCenter.default.addObserver(
            self, selector: #selector(handleOpenUrl(_:)), name: .capacitorOpenURL, object: nil
        )
    }

    deinit {
        NotificationCenter.default.removeObserver(self)
    }

    @objc private func handleOpenUrl(_ notification: Notification) {
        guard let object = notification.object as? [String: Any], let url = object["url"] as? URL else {
            return
        }
        let options = object["options"] as? [UIApplication.OpenURLOptionsKey: Any] ?? [:]
        _ = MsAuthPlugin.checkAppOpen(url: url, options: options)
    }

    @objc func login(_ call: CAPPluginCall) {
        // createContextFromPluginCall already rejects the call on failure
        guard let context = createContextFromPluginCall(call) else {
            return
        }

        let request = TokenRequest(
            scopes: call.getArray("scopes", String.self) ?? [],
            promptType: getPromptType(call.getString("prompt")),
            domainHint: call.getString("domainHint")
        )

        let completion: (Result<MSALResult, PluginError>) -> Void = { outcome in
            switch outcome {
            case .success(let result):
                call.resolve(self.toLoginResult(result))
            case .failure(let error):
                call.reject(error.message, error.code?.rawValue, error.underlying)
            }
        }

        loadCurrentAccount(applicationContext: context) { account in
            guard let currentAccount = account else {
                self.acquireTokenInteractively(applicationContext: context, request: request, account: nil, completion: completion)
                return
            }

            self.acquireTokenSilently(applicationContext: context, request: request, account: currentAccount, completion: completion)
        }
    }

    @objc func logout(_ call: CAPPluginCall) {
        // createContextFromPluginCall already rejects the call on failure
        guard let context = createContextFromPluginCall(call) else {
            return
        }

        guard let bridgeViewController = bridge?.viewController else {
            call.reject("Unable to get the Capacitor view controller.")
            return
        }

        loadCurrentAccount(applicationContext: context) { account in
            guard let currentAccount = account else {
                call.reject("Nothing to sign out from.", ErrorCode.noAccount.rawValue)
                return
            }

            let signoutParameters = self.createSignoutParameters(viewController: bridgeViewController)
            context.signout(with: currentAccount, signoutParameters: signoutParameters, completionBlock: { _, error in
                if let error = error {
                    CAPLog.print("[MsAuthPlugin] Unable to sign out: \(error)")
                    call.reject("Unable to sign out.", self.isUserCanceled(error) ? ErrorCode.userCanceled.rawValue : nil, error)
                    return
                }

                call.resolve()
            })
        }
    }

    @objc func logoutAll(_ call: CAPPluginCall) {
        // createContextFromPluginCall already rejects the call on failure
        guard let context = createContextFromPluginCall(call) else {
            return
        }

        guard let bridgeViewController = bridge?.viewController else {
            call.reject("Unable to get the Capacitor view controller.")
            return
        }

        let accounts: [MSALAccount]
        do {
            accounts = try context.allAccounts()
        } catch {
            CAPLog.print("[MsAuthPlugin] Unable to read the cached accounts: \(error)")
            call.reject("Unable to sign out.", nil, error)
            return
        }

        if accounts.isEmpty {
            call.resolve()
            return
        }

        var completed = 0
        var failed = false

        accounts.forEach {
            let signoutParameters = createSignoutParameters(viewController: bridgeViewController)
            context.signout(with: $0, signoutParameters: signoutParameters, completionBlock: { _, error in
                completed += 1

                if let error = error {
                    CAPLog.print("[MsAuthPlugin] Unable to sign out: \(error)")

                    if !failed {
                        failed = true
                        call.reject("Unable to sign out.", self.isUserCanceled(error) ? ErrorCode.userCanceled.rawValue : nil, error)
                    }
                    return
                }

                if completed == accounts.count && !failed {
                    call.resolve()
                }
            })
        }
    }

    /// Hands a URL the app was opened with to MSAL. Capacitor apps do not need to call this: the plugin
    /// handles the redirect itself. It stays public for apps that open URLs without Capacitor.
    public static func checkAppOpen(url: URL, options: [UIApplication.OpenURLOptionsKey: Any] = [:]) -> Bool {
        MSALPublicClientApplication.handleMSALResponse(
            url, sourceApplication: options[UIApplication.OpenURLOptionsKey.sourceApplication] as? String
        )
    }

    // MARK: - Context

    private func createContextFromPluginCall(_ call: CAPPluginCall) -> MSALPublicClientApplication? {
        guard let clientId = call.getString("clientId"), !clientId.isEmpty else {
            call.reject("Invalid client ID specified.", ErrorCode.invalidOptions.rawValue)
            return nil
        }
        let tenant = call.getString("tenant")
        let authorityURL = call.getString("authorityUrl")
        let authorityTypeString = call.getString("authorityType") ?? "AAD"

        guard ["AAD", "B2C", "CIAM"].contains(authorityTypeString),
              let authorityType = AuthorityType(rawValue: authorityTypeString.lowercased()) else {
            call.reject("Invalid authorityType specified. Only AAD, B2C and CIAM are supported.", ErrorCode.invalidOptions.rawValue)
            return nil
        }

        guard let url = URL(string: authorityURL ?? "https://login.microsoftonline.com/\(tenant ?? "common")") else {
            call.reject("Invalid authorityUrl or tenant specified.", ErrorCode.invalidOptions.rawValue)
            return nil
        }

        do {
            return try createContext(
                clientId: clientId, authorityType: authorityType, authorityURL: url, redirectUri: call.getString("redirectUri")
            )
        } catch {
            CAPLog.print("[MsAuthPlugin] Unable to create the MSAL context: \(error)")
            call.reject("Unable to create the MSAL context.", ErrorCode.invalidOptions.rawValue, error)
            return nil
        }
    }

    private func createContext(
        clientId: String, authorityType: AuthorityType, authorityURL: URL, redirectUri: String?
    ) throws -> MSALPublicClientApplication {
        let authority: MSALAuthority
        switch authorityType {
        case .aad:
            authority = try MSALAADAuthority(url: authorityURL)
        case .b2c:
            authority = try MSALB2CAuthority(url: authorityURL)
        case .ciam:
            authority = try MSALCIAMAuthority(url: authorityURL)
        }

        // MSAL checks the redirect URI and defaults to msauth.<bundle id>://auth.
        let msalConfiguration = MSALPublicClientApplicationConfig(clientId: clientId, redirectUri: redirectUri, authority: authority)
        msalConfiguration.knownAuthorities = [authority]
        return try MSALPublicClientApplication(configuration: msalConfiguration)
    }

    // MARK: - Accounts

    typealias AccountCompletion = (MSALAccount?) -> Void

    func loadCurrentAccount(applicationContext: MSALPublicClientApplication, completion: @escaping AccountCompletion) {
        let msalParameters = MSALParameters()
        msalParameters.completionBlockQueue = DispatchQueue.main

        do {
            let accounts = try applicationContext.allAccounts()
            if accounts.count > 1 {
                let authorityUrl = applicationContext.configuration.authority.url.absoluteString
                // Prefer the account whose tenant matches the authority; fall back to the first one for
                // multi-tenant app registrations.
                let match = accounts.first { account in
                    account.tenantProfiles?.contains { profile in
                        guard let tenantId = profile.tenantId else {
                            return false
                        }
                        return authorityUrl.contains(tenantId)
                    } ?? false
                }
                completion(match ?? accounts[0])
                return
            }
        } catch {
            CAPLog.print("[MsAuthPlugin] Unable to read the cached accounts: \(error)")
        }

        applicationContext.getCurrentAccount(with: msalParameters, completionBlock: { currentAccount, _, error in
            if let error = error {
                CAPLog.print("[MsAuthPlugin] Unable to read the current account: \(error)")
                completion(nil)
                return
            }

            completion(currentAccount)
        })
    }

    // MARK: - Tokens

    struct TokenRequest {
        let scopes: [String]
        let promptType: MSALPromptType
        let domainHint: String?
    }

    struct PluginError: Error {
        let message: String
        let code: ErrorCode?
        let underlying: Error?
    }

    func acquireTokenInteractively(
        applicationContext: MSALPublicClientApplication,
        request: TokenRequest,
        account: MSALAccount?,
        completion: @escaping (Result<MSALResult, PluginError>) -> Void
    ) {
        guard let bridgeViewController = bridge?.viewController else {
            completion(.failure(PluginError(message: "Unable to get the Capacitor view controller.", code: nil, underlying: nil)))
            return
        }

        let webviewParameters = MSALWebviewParameters(authPresentationViewController: bridgeViewController)
        let parameters = MSALInteractiveTokenParameters(scopes: request.scopes, webviewParameters: webviewParameters)
        parameters.promptType = request.promptType
        parameters.loginHint = account?.username
        if let domainHint = request.domainHint {
            parameters.extraQueryParameters = ["domain_hint": domainHint]
        }

        applicationContext.acquireToken(with: parameters) { result, error in
            if let error = error {
                CAPLog.print("[MsAuthPlugin] Unable to acquire a token interactively: \(error)")
                if self.isUserCanceled(error) {
                    completion(.failure(PluginError(message: "The user canceled the sign-in.", code: .userCanceled, underlying: error)))
                } else {
                    completion(.failure(PluginError(message: "Unable to sign in.", code: nil, underlying: error)))
                }
                return
            }

            guard let result = result else {
                completion(.failure(PluginError(message: "Unable to sign in.", code: nil, underlying: nil)))
                return
            }

            completion(.success(result))
        }
    }

    func acquireTokenSilently(
        applicationContext: MSALPublicClientApplication,
        request: TokenRequest,
        account: MSALAccount,
        completion: @escaping (Result<MSALResult, PluginError>) -> Void
    ) {
        let parameters = MSALSilentTokenParameters(scopes: request.scopes, account: account)

        applicationContext.acquireTokenSilent(with: parameters) { result, error in
            if let error = error {
                let nsError = error as NSError
                if nsError.domain == MSALErrorDomain && nsError.code == MSALError.interactionRequired.rawValue {
                    DispatchQueue.main.async {
                        self.acquireTokenInteractively(
                            applicationContext: applicationContext, request: request, account: account, completion: completion
                        )
                    }
                    return
                }

                CAPLog.print("[MsAuthPlugin] Unable to acquire a token silently: \(error)")
                completion(.failure(PluginError(message: "Unable to sign in.", code: nil, underlying: error)))
                return
            }

            guard let result = result else {
                completion(.failure(PluginError(message: "Unable to sign in.", code: nil, underlying: nil)))
                return
            }

            completion(.success(result))
        }
    }

    // MARK: - Helpers

    func getPromptType(_ prompt: String?) -> MSALPromptType {
        switch prompt?.lowercased() {
        case nil, "select_account":
            return .selectAccount
        case "login":
            return .login
        case "consent":
            return .consent
        case "none":
            return .promptIfNecessary
        case "create":
            return .create
        case let .some(value):
            CAPLog.print("[MsAuthPlugin] Unknown prompt option: \(value)")
            return .selectAccount
        }
    }

    func toLoginResult(_ result: MSALResult) -> [String: Any] {
        var account: [String: Any] = [:]
        if let username = result.account.username {
            account["username"] = username
        }
        if let tenantId = result.tenantProfile.tenantId {
            account["tenantId"] = tenantId
        }

        var loginResult: [String: Any] = [
            "accessToken": result.accessToken,
            "idToken": result.idToken ?? "",
            "scopes": result.scopes,
            "account": account
        ]
        if let expiresOn = result.expiresOn {
            loginResult["expiresOn"] = Int64(expiresOn.timeIntervalSince1970 * 1000)
        }
        return loginResult
    }

    private func createSignoutParameters(viewController: UIViewController) -> MSALSignoutParameters {
        let webviewParameters = MSALWebviewParameters(authPresentationViewController: viewController)
        let signoutParameters = MSALSignoutParameters(webviewParameters: webviewParameters)
        // Only remove the account from the app; keep the browser session for other apps.
        signoutParameters.signoutFromBrowser = false
        return signoutParameters
    }

    private func isUserCanceled(_ error: Error) -> Bool {
        let nsError = error as NSError
        return nsError.domain == MSALErrorDomain && nsError.code == MSALError.userCanceled.rawValue
    }
}

enum AuthorityType: String {
    case aad
    case b2c
    case ciam
}
