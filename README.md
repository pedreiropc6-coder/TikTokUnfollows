# TikTok Unfollow Helper (Código-fonte Android / Kotlin)

Projeto Android em Kotlin que utiliza o **Serviço de Acessibilidade (`AccessibilityService`)** para identificar botões com o texto **"Seguindo"** (ignorando **"Amigos"**) na tela de Seguindo do TikTok, clicar neles e rolar a lista para cima automaticamente.

## Como compilar o APK no Android Studio

1. Extraia este arquivo `.zip` em uma pasta no seu computador.
2. Abra o **Android Studio** e selecione **Open** (Abrir), apontando para a pasta `TikTokUnfollow`.
3. Aguarde o Gradle sincronizar e baixar as dependências.
4. No menu superior, clique em **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Ao concluir, clique em **locate** na notificação do Android Studio para pegar o arquivo `app-debug.apk` e transfira para o celular.

## Como usar no celular

1. Instale o APK e abra o app **TikTok Unfollow Helper**.
2. Toque em **Ativar Serviço de Acessibilidade** e habilite o serviço nas configurações do Android.
3. Defina o limite por sessão (padrão: 30, máximo: 30) e o intervalo mínimo em milissegundos (padrão: 3000 ms (mínimo)).
4. Abra o TikTok, vá até o seu **Perfil > Seguindo** e toque no botão flutuante **Iniciar** no canto superior esquerdo.
5. Para interromper a qualquer momento, toque em **Pausar**.

> **Aviso:** O uso de automação em massa viola os Termos de Serviço do TikTok e pode gerar bloqueios temporários ou restrições na conta. Use limites baixos por sessão; o app restringe cada sessão a no máximo 30 ações e exige intervalo mínimo de 3 segundos.
