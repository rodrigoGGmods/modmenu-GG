// Aimbot do Strike Ops (com.ta.strike.ops) 2.0.16, 64 bits. Partidas offline contra bots.
//
// Ideia: o jogo já escolhe um inimigo para a mira assistida (classe UICrossHair).
// A cada quadro o aimbot pega esse inimigo, calcula o ângulo e gira a câmera.
//
// Os offsets são do dump. Se o jogo atualizar, faça outro dump e confira todos.
#ifndef STRIKE_OPS_AIMBOT_HPP
#define STRIKE_OPS_AIMBOT_HPP

#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <cstring>

namespace StrikeOps {

    struct Vector3 { float x, y, z; };
    struct Quaternion { float x, y, z, w; };

    // ---------------------------------------------------------------- endereços

    // UICrossHair.Update(): o jogo chama uma vez por quadro
    #define STRIKE_UICROSSHAIR_UPDATE "0x144FA1C"

    namespace UICrossHair {
        constexpr uintptr_t InputControl = 0x20;
        constexpr uintptr_t smoothLook = 0x28;             // SmoothMouseLook
        constexpr uintptr_t m_CurrentTrackedEnemy = 0x40;  // inimigo escolhido pelo jogo
        constexpr uintptr_t player = 0x58;                 // FPSPlayer
        constexpr uintptr_t AssistedTargetingRadius = 0x80;
        constexpr uintptr_t AssistedTargetingRadiusTemp = 0x84;
        constexpr uintptr_t MinAssistDot = 0x90;
        constexpr uintptr_t CloseRangeTargetingRadius = 0x98;
        constexpr uintptr_t CloseRangeMinAssistDot = 0x9C;
        constexpr uintptr_t targetCenter = 0xB8;           // Vector3: centro do inimigo
    }
    namespace InputControl {
        constexpr uintptr_t fireHold = 0x28;               // bool: botão de tiro apertado
    }
    namespace FPSPlayer {
        constexpr uintptr_t mainCamTransform = 0x140;      // Transform da câmera
    }
    namespace SmoothMouseLook {
        constexpr uintptr_t minimumY = 0x50;
        constexpr uintptr_t maximumY = 0x54;
        constexpr uintptr_t rotationX = 0x58;              // esquerda / direita, em graus
        constexpr uintptr_t rotationY = 0x5C;              // cima / baixo, em graus
        constexpr uintptr_t yQuaternion = 0x70;
        constexpr uintptr_t originalRotation = 0x90;
    }
    constexpr uintptr_t m_CachedPtr = 0x10;                // 0 = o Unity já destruiu o objeto

    // ---------------------------------------------------------------- opções do menu

    inline std::atomic<bool> ligado{false};
    inline std::atomic<bool> soAtirando{true};
    inline std::atomic<int> suavidade{1};   // 1 = gruda na hora, 10 = bem suave
    inline std::atomic<int> alcance{1};     // 1 = normal do jogo
    inline std::atomic<int> alturaCm{0};    // sobe o ponto de mira

    // ---------------------------------------------------------------- estado, para o botão de teste

    enum Estado {
        SEM_HOOK, ESPERANDO, CLASSE_ERRADA, SEM_CAMERA, SEM_INIMIGO, SEM_POSICAO, PRONTO, MIRANDO
    };
    inline std::atomic<int> estado{SEM_HOOK};
    inline std::atomic<float> distancia{0}, faltaX{0}, faltaY{0};

    // Funções do Unity, preenchidas pelo Main.cpp (e trocadas por falsas no teste)
    inline bool (*ehDaClasse)(void *objeto, const char *nome) = nullptr;
    inline bool (*posicaoDe)(void *transform, Vector3 &saida) = nullptr;

    // ---------------------------------------------------------------- ajudantes

    template<typename T>
    T &campo(void *objeto, uintptr_t offset) { return *(T *) ((uintptr_t) objeto + offset); }

    inline bool vivo(void *objeto) { return objeto && campo<void *>(objeto, m_CachedPtr); }

    inline float graus(float rad) { return rad * 57.29578f; }

    // Deixa o ângulo entre -180 e 180, para girar sempre pelo lado mais curto
    inline float menorVolta(float g) { return std::remainder(g, 360.0f); }

    // Para onde a rotação aponta
    inline Vector3 frente(const Quaternion &q) {
        return {2 * (q.x * q.z + q.w * q.y), 2 * (q.y * q.z - q.w * q.x), 1 - 2 * (q.x * q.x + q.y * q.y)};
    }

    inline bool normal(const Vector3 &v) {
        return std::isfinite(v.x) && std::isfinite(v.y) && std::isfinite(v.z);
    }

    inline float distanciaEntre(const Vector3 &a, const Vector3 &b) {
        return std::sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) + (a.z - b.z) * (a.z - b.z));
    }

    // ---------------------------------------------------------------- alcance da mira assistida

    // Guarda os valores do jogo e multiplica. Com o alcance em 1 (ou desligado) eles voltam ao normal.
    inline void ajustarAlcance(void *mira) {
        static void *dona = nullptr;
        static float original[5];
        static int aplicado = 1;
        const uintptr_t raios[] = {UICrossHair::AssistedTargetingRadius, UICrossHair::AssistedTargetingRadiusTemp,
                                   UICrossHair::CloseRangeTargetingRadius};
        const uintptr_t angulos[] = {UICrossHair::MinAssistDot, UICrossHair::CloseRangeMinAssistDot};

        if (dona != mira) { // partida nova: objeto novo, com os valores originais
            dona = mira;
            aplicado = 1;
        }
        int m = ligado ? alcance.load() : 1;
        if (m == aplicado) return;
        if (aplicado == 1) {
            for (int i = 0; i < 3; i++) original[i] = campo<float>(mira, raios[i]);
            for (int i = 0; i < 2; i++) original[3 + i] = campo<float>(mira, angulos[i]);
        }
        for (int i = 0; i < 3; i++) campo<float>(mira, raios[i]) = original[i] * (float) m;
        for (int i = 0; i < 2; i++) { // cosseno do ângulo: quanto menor, mais aberto
            float aberto = 1 - (1 - original[3 + i]) * (float) (m * m);
            campo<float>(mira, angulos[i]) = m == 1 ? original[3 + i] : std::fmax(aberto, std::fmin(original[3 + i], 0.5f));
        }
        aplicado = m;
    }

    // ---------------------------------------------------------------- mirar

    inline Estado mirar(void *mira) {
        void *olhar = campo<void *>(mira, UICrossHair::smoothLook);
        void *jogador = campo<void *>(mira, UICrossHair::player);
        if (!vivo(olhar) || !vivo(jogador)) return SEM_CAMERA;

        // 1. De onde eu olho
        void *camera = campo<void *>(jogador, FPSPlayer::mainCamTransform);
        Vector3 eu{};
        if (!vivo(camera) || !ehDaClasse(camera, "Transform") || !posicaoDe(camera, eu)) return SEM_CAMERA;

        // 2. Onde está o inimigo que o jogo escolheu
        void *inimigo = campo<void *>(mira, UICrossHair::m_CurrentTrackedEnemy);
        if (!vivo(inimigo)) return SEM_INIMIGO;
        Vector3 alvo = campo<Vector3>(mira, UICrossHair::targetCenter);
        Vector3 pe{};
        if (ehDaClasse(inimigo, "Transform") && posicaoDe(inimigo, pe)) {
            // targetCenter velho ou em outra medida: usa a posição do inimigo, na altura do peito
            if (!normal(alvo) || distanciaEntre(alvo, pe) > 4) alvo = {pe.x, pe.y + 1.2f, pe.z};
        }
        alvo.y += (float) alturaCm / 100.0f;
        float d = distanciaEntre(alvo, eu);
        if (!normal(alvo) || !normal(eu) || d < 0.3f || d > 1000) return SEM_POSICAO;

        // 3. Ângulo do mundo até o inimigo
        float dx = alvo.x - eu.x, dy = alvo.y - eu.y, dz = alvo.z - eu.z;
        float yaw = graus(std::atan2(dx, dz));
        float pitch = graus(std::atan2(dy, std::sqrt(dx * dx + dz * dz)));

        // 4. Do ângulo do mundo para o ângulo do jogo: rotationX conta a partir da rotação inicial
        Vector3 inicio = frente(campo<Quaternion>(olhar, SmoothMouseLook::originalRotation));
        float &rotX = campo<float>(olhar, SmoothMouseLook::rotationX);
        float &rotY = campo<float>(olhar, SmoothMouseLook::rotationY);
        // Descobre se rotationY positivo olha para cima ou para baixo neste jogo.
        // Só com a mira parada: logo depois de girar, yQuaternion ainda é o do quadro anterior.
        static float sinal = 1;
        float subindo = graus(std::asin(std::fmax(-1.0f, std::fmin(1.0f,
                frente(campo<Quaternion>(olhar, SmoothMouseLook::yQuaternion)).y))));
        if (estado != MIRANDO && std::fabs(rotY) > 5 && std::fabs(std::fabs(subindo) - std::fabs(rotY)) < 2)
            sinal = subindo * rotY > 0 ? 1.0f : -1.0f;

        float fx = menorVolta(yaw - graus(std::atan2(inicio.x, inicio.z)) - rotX);
        float fy = menorVolta(pitch * sinal - rotY);
        if (!std::isfinite(fx) || !std::isfinite(fy)) return SEM_POSICAO;
        distancia = d;
        faltaX = fx;
        faltaY = fy;

        // 5. Gira a câmera
        if (soAtirando) {
            void *botoes = campo<void *>(mira, UICrossHair::InputControl);
            if (!vivo(botoes) || !campo<bool>(botoes, InputControl::fireHold)) return PRONTO;
        }
        float passo = 1.0f / (float) std::max(1, suavidade.load());
        rotX += fx * passo;
        float novoY = rotY + fy * passo;
        float minY = campo<float>(olhar, SmoothMouseLook::minimumY), maxY = campo<float>(olhar, SmoothMouseLook::maximumY);
        if (minY < maxY) novoY = std::fmin(std::fmax(novoY, minY), maxY);
        rotY = novoY;
        return MIRANDO;
    }

    // Chame dentro do hook de UICrossHair.Update
    template<typename Original>
    void quadro(void *mira, Original original) {
        // RVA de outra versão do jogo: não mexe em nada
        bool certa = vivo(mira) && ehDaClasse && posicaoDe && ehDaClasse(mira, "UICrossHair");
        if (certa) ajustarAlcance(mira);
        original(); // o jogo escolhe o inimigo aqui
        if (!certa) estado = CLASSE_ERRADA;
        else if (ligado) estado = mirar(mira);
        else estado = ESPERANDO;
    }
}

#endif //STRIKE_OPS_AIMBOT_HPP
